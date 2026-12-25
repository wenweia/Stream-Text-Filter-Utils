package net.wenweia.wynn.stfu.integrations.settings;

import com.wynntils.handlers.chat.type.RecipientType;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.chat.LinePatterns;
import net.wenweia.wynn.stfu.chat.SentCommands;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.util.SavedState;
import net.wenweia.wynn.stfu.util.SavedState.ServerSetting;

/**
 * A row that works through one of Wynncraft's {@code /toggle} commands. Such a command flips a
 * setting of your account and answers with the new value, and nothing else tells what it was. So the
 * last answer is remembered, and the command is sent only when that is not the wanted value. If the
 * answers stop making sense, it tries again now and then.
 */
public final class ServerToggle {

    /** {@code about} is found in the part of the answer that names the setting. */
    private record Command(Toggle row, String name, Pattern about) {}

    /** A new row that such a command can do is one line here. */
    private static final List<Command> COMMANDS =
            List.of(
                    command(Toggle.BOMB_BELLS, "bombbell", "bomb"),
                    command(Toggle.GUILD_WARS, "war", "\\bwars?\\b"),
                    command(Toggle.FRIEND_MOVEMENT, "friendpopups", "friend"));

    private static Command command(Toggle row, String name, String about) {
        return new Command(row, name, Pattern.compile(about, Pattern.CASE_INSENSITIVE));
    }

    /** The first command may flip the setting the wrong way, and the second then flips it back. */
    private static final int MOST_SENDS = 2;

    /** The wait before trying again after a first failure. It grows by as much after each one. */
    private static final long RETRY_AFTER = TimeUnit.MINUTES.toMillis(10);

    private final Toggle row;
    private final String name;
    private final Pattern about;
    private final SentCommands commands;
    private final SavedState state;
    private final Supplier<String> account;
    private final BooleanSupplier onWorld;
    private final LongSupplier clock;

    private int failures;
    private long retryAt;
    private boolean waiting;
    private Boolean target;
    private int sends;

    /** Set while the answers are not understood, so that the command is sent only rarely. */
    private boolean unclear;

    /** Whether the last command got no answer, such as when the connection dropped. */
    private boolean unanswered;

    private boolean rowWasOn;

    /** One for each such command. {@code account} is the id of the account in use. */
    public static List<ServerToggle> all(
            SentCommands commands,
            SavedState state,
            Supplier<String> account,
            BooleanSupplier onWorld,
            LongSupplier clock) {
        return COMMANDS.stream()
                .map(command -> new ServerToggle(command, commands, state, account, onWorld, clock))
                .toList();
    }

    private ServerToggle(
            Command command,
            SentCommands commands,
            SavedState state,
            Supplier<String> account,
            BooleanSupplier onWorld,
            LongSupplier clock) {
        this.row = command.row();
        this.name = command.name();
        this.about = command.about();
        this.commands = commands;
        this.state = state;
        this.account = account;
        this.onWorld = onWorld;
        this.clock = clock;
        this.rowWasOn = StfuConfig.current().isOn(row);
        RowNotes.register(row, () -> unclear ? RowNotes.commandUnclear("toggle " + name) : null);
    }

    private ServerSetting known() {
        return state.commands
                .computeIfAbsent(account.get(), id -> new HashMap<>())
                .computeIfAbsent(name, id -> new ServerSetting());
    }

    /** Sends the command if it is needed. Call it every tick. */
    public void tick() {
        ServerSetting known = known();
        boolean rowIsOn = StfuConfig.current().isOn(row);
        if (rowIsOn != rowWasOn) {
            rowWasOn = rowIsOn;
            if (unclear) sends = 0;
            unclear = false;
            failures = 0;
        }
        if (waiting || !onWorld.getAsBoolean()) return;
        if (unclear && clock.getAsLong() < retryAt) return;

        boolean active = row.isActive();
        if (active && known.hiddenBefore == null && Boolean.TRUE.equals(known.hidden)) {
            known.hiddenBefore = true;
            state.save();
        }
        if (!active && known.hiddenBefore != null && known.hiddenBefore.equals(known.hidden)) {
            // Back to how it was. From here on, it is yours to change.
            known.hiddenBefore = null;
            state.save();
        }

        Boolean wanted = active ? Boolean.TRUE : known.hiddenBefore;
        if (!Objects.equals(wanted, target)) {
            target = wanted;
            sends = 0;
        }
        if (wanted == null || wanted.equals(known.hidden) || sends == MOST_SENDS) return;
        sends++;
        waiting = true;
        commands.send(
                "toggle " + name,
                line -> hiddenAfter(line) != null,
                1,
                this::onAnswer,
                this::onSilence);
    }

    private void onAnswer(ChatLine line) {
        waiting = false;
        ServerSetting known = known();
        boolean hidden = hiddenAfter(line);
        if (Boolean.TRUE.equals(target) && known.hiddenBefore == null) {
            // Only the first command tells how it was. If its answer got lost, it was most likely
            // Wynncraft's default.
            known.hiddenBefore = sends == 1 && !hidden;
        }
        // The lost one may have done its work, and this one undone it, so allow one more.
        if (unanswered) sends = 1;
        unanswered = false;
        failures = 0;
        unclear = false;
        known.hidden = hidden;
        state.save();
    }

    private void onSilence() {
        waiting = false;
        unanswered = true;
        if (sends < MOST_SENDS) return;
        // An even number, so they changed nothing. The next try starts anew.
        sends = 0;
        failures++;
        retryAt = clock.getAsLong() + failures * RETRY_AFTER;
        unclear = true;
    }

    /** Notices when you run the command yourself. Give it every line that STFU did not ask for. */
    public void observe(ChatLine line) {
        Boolean hidden = hiddenAfter(line);
        if (hidden == null) return;
        ServerSetting known = known();
        known.hidden = hidden;
        unclear = false;
        failures = 0;
        StfuConfig config = StfuConfig.current();
        if (config.isOn(Toggle.DISABLE_STFU)) {
            known.hiddenBefore = null;
        } else {
            // The row follows, so that it never undoes what you just did.
            if (!hidden) known.hiddenBefore = null;
            else if (known.hiddenBefore == null) known.hiddenBefore = false;
            if (config.isOn(row) != hidden) config.set(row, hidden);
            rowWasOn = hidden;
        }
        state.save();
    }

    /** Whether the setting is hidden according to {@code line}, or null if it does not say. */
    private Boolean hiddenAfter(ChatLine line) {
        if (line.type() != RecipientType.INFO) return null;
        Matcher answer = LinePatterns.TOGGLE_REPLY.matcher(line.text(ChatLine.Form.UNWRAPPED));
        if (!answer.find() || !about.matcher(answer.group("what")).find()) return null;
        return answer.group("hidden") != null;
    }
}
