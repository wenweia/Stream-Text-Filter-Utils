package net.wenweia.wynn.stfu.integrations.settings;

import com.wynntils.handlers.chat.type.RecipientType;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.chat.LinePatterns;
import net.wenweia.wynn.stfu.chat.SentCommands;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.util.SavedState;
import net.wenweia.wynn.stfu.util.SavedState.Ghosts;

/**
 * Hides player ghosts through Wynncraft's {@code /toggle ghosts}. Unlike the commands of {@link
 * ServerToggle}, this one takes the value to set: none, low, medium, high or all. Without ghosts,
 * Wynncraft also doesn't send what they say.
 */
public final class GhostLimit {

    private static final Toggle ROW = Toggle.HIDE_GHOSTS;
    private static final String COMMAND = "toggle ghosts ";
    private static final String NONE = "none";

    /** What to give back if STFU never saw what you had. Wynncraft tells it only when it changes. */
    private static final String UNKNOWN = "all";

    /** This many commands in a row without an answer mean that something changed. */
    private static final int UNCLEAR_AFTER = 2;

    /** The wait before trying again after that. */
    private static final long RETRY_AFTER = TimeUnit.MINUTES.toMillis(10);

    private final SentCommands commands;
    private final SavedState state;
    private final Supplier<String> account;
    private final BooleanSupplier onWorld;
    private final LongSupplier clock;

    private boolean waiting;

    /** How many commands in a row got no answer that makes sense. */
    private int silences;

    private long retryAt;
    private boolean rowWasOn;

    /** {@code account} is the id of the account in use. */
    public GhostLimit(
            SentCommands commands,
            SavedState state,
            Supplier<String> account,
            BooleanSupplier onWorld,
            LongSupplier clock) {
        this.commands = commands;
        this.state = state;
        this.account = account;
        this.onWorld = onWorld;
        this.clock = clock;
        rowWasOn = StfuConfig.current().isOn(ROW);
        RowNotes.register(ROW, () -> isUnclear() ? RowNotes.commandUnclear(COMMAND.strip()) : null);
    }

    private boolean isUnclear() {
        return silences >= UNCLEAR_AFTER;
    }

    private Ghosts known() {
        return state.ghosts.computeIfAbsent(account.get(), id -> new Ghosts());
    }

    /** Sends the command if it is needed. Call it every tick. */
    public void tick() {
        boolean rowIsOn = StfuConfig.current().isOn(ROW);
        if (rowIsOn != rowWasOn) {
            rowWasOn = rowIsOn;
            silences = 0;
        }
        if (waiting || !onWorld.getAsBoolean()) return;
        if (isUnclear() && clock.getAsLong() < retryAt) return;

        Ghosts known = known();
        if (ROW.isActive()) {
            if (known.limitBefore == null) {
                known.limitBefore = known.limit == null ? UNKNOWN : known.limit;
                state.save();
            }
            if (!NONE.equals(known.limit)) send(NONE);
        } else if (known.limitBefore != null) {
            if (known.limitBefore.equals(known.limit)) {
                // Back to how it was. From here on, it is yours to change.
                known.limitBefore = null;
                state.save();
            } else {
                send(known.limitBefore);
            }
        }
    }

    private void send(String limit) {
        waiting = true;
        commands.send(
                COMMAND + limit,
                line -> limit.equals(limitIn(line)),
                1,
                line -> {
                    waiting = false;
                    silences = 0;
                    known().limit = limit;
                    state.save();
                },
                () -> {
                    waiting = false;
                    silences++;
                    retryAt = clock.getAsLong() + RETRY_AFTER;
                });
    }

    /** Notices when you run the command yourself. Give it every line that STFU did not ask for. */
    public void observe(ChatLine line) {
        String limit = limitIn(line);
        if (limit == null) return;
        silences = 0;
        Ghosts known = known();
        StfuConfig config = StfuConfig.current();
        boolean hidden = limit.equals(NONE);
        if (config.isOn(Toggle.DISABLE_STFU) || !hidden) {
            known.limitBefore = null;
        } else if (known.limitBefore == null) {
            known.limitBefore = known.limit == null ? UNKNOWN : known.limit;
        }
        known.limit = limit;
        state.save();
        if (config.isOn(Toggle.DISABLE_STFU)) return;
        // The row follows, so that it never undoes what you just did.
        if (config.isOn(ROW) != hidden) config.set(ROW, hidden);
        rowWasOn = hidden;
    }

    /** The limit that {@code line} says you have now, or null if it does not say. */
    private static String limitIn(ChatLine line) {
        if (line.type() != RecipientType.INFO) return null;
        Matcher answer = LinePatterns.GHOSTS_REPLY.matcher(line.text(ChatLine.Form.UNWRAPPED));
        return answer.find() ? answer.group("limit") : null;
    }
}
