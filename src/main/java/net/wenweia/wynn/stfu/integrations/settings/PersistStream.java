package net.wenweia.wynn.stfu.integrations.settings;

import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.chat.LinePatterns;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.util.SavedState;

/**
 * Keeps Wynncraft's {@code /stream} on from when you switch it on until you switch it off. Every
 * world change silently switches it off, so this sends it again after each. The command flips it, so
 * it is sent only while it is off, and once per world.
 *
 * <p>The answer stays in the chat, where vetsmod reads it.</p>
 */
public final class PersistStream {

    /** What {@code joinedAt} gives while you are not on a world. */
    public static final long NOT_ON_WORLD = -1;

    /** Gives Wynntils time to notice that it is on already. */
    private static final long WAIT = TimeUnit.SECONDS.toMillis(1);

    /** An answer later than this is to a command of yours. */
    private static final long ANSWERED_BY = TimeUnit.SECONDS.toMillis(30);

    private static final Toggle ROW = Toggle.PERSIST_STREAM;

    private final Consumer<String> sender;
    private final BooleanSupplier isOn;
    private final LongSupplier joinedAt;
    private final SavedState state;
    private final Supplier<String> account;
    private final LongSupplier clock;

    /** When you joined the world that the fields below are about. */
    private long world = NOT_ON_WORLD;

    private boolean wasOn;
    private int sends;
    private int mostSends;

    /** Whether the last command from here still waits for its answer. */
    private boolean waiting;

    private long sentAt;

    /**
     * {@code sender} sends a command, given without its slash. {@code joinedAt} is when you joined
     * the world you are on, by {@code clock}. {@code account} is the id of the account in use.
     */
    public PersistStream(
            Consumer<String> sender,
            BooleanSupplier isOn,
            LongSupplier joinedAt,
            SavedState state,
            Supplier<String> account,
            LongSupplier clock) {
        this.sender = sender;
        this.isOn = isOn;
        this.joinedAt = joinedAt;
        this.state = state;
        this.account = account;
        this.clock = clock;
    }

    /** Sends the command if it is needed. Call it every tick. */
    public void tick() {
        long current = joinedAt.getAsLong();
        if (current != world) {
            world = current;
            wasOn = false;
            sends = 0;
            mostSends = 1;
            waiting = false;
            // Wynncraft has just switched it off, and nothing is to switch it on again.
            if (world != NOT_ON_WORLD && !ROW.isActive()) remember(false);
        }
        if (world == NOT_ON_WORLD || clock.getAsLong() - world < WAIT) return;
        if (!ROW.isActive() || !state.streaming.contains(account.get())) return;
        if (isOn.getAsBoolean()) wasOn = true;
        if (wasOn || sends == mostSends) return;
        sends++;
        waiting = true;
        sentAt = clock.getAsLong();
        sender.accept("stream");
    }

    /** Notices when it is switched on or off. Give it every line. */
    public void observe(ChatLine line) {
        Matcher answer = LinePatterns.STREAM_REPLY.matcher(line.text(ChatLine.Form.UNWRAPPED));
        if (!answer.find()) return;
        boolean on = answer.group("on") != null;
        boolean isOurs = waiting && clock.getAsLong() - sentAt < ANSWERED_BY;
        waiting = false;
        if (on) wasOn = true;
        if (isOurs && !on) {
            // It was on after all, so it has to be sent once more.
            mostSends = 2;
        } else {
            remember(on);
        }
    }

    private void remember(boolean on) {
        String id = account.get();
        if (on ? state.streaming.add(id) : state.streaming.remove(id)) state.save();
    }
}
