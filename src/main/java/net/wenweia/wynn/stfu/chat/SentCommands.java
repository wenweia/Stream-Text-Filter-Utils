package net.wenweia.wynn.stfu.chat;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/** Sends commands for you, and picks the server's answers to them out of the chat. */
public final class SentCommands {

    /** Long enough for a command to wait its turn behind a few others. */
    private static final long ANSWERED_BY = TimeUnit.SECONDS.toMillis(30);

    private static final class Sent {
        final Predicate<ChatLine> isAnswer;
        final Consumer<ChatLine> onAnswer;
        final Runnable onSilence;
        final long sentAt;
        int linesLeft;
        boolean answered;

        Sent(
                Predicate<ChatLine> isAnswer,
                int lines,
                Consumer<ChatLine> onAnswer,
                Runnable onSilence,
                long sentAt) {
            this.isAnswer = isAnswer;
            this.linesLeft = lines;
            this.onAnswer = onAnswer;
            this.onSilence = onSilence;
            this.sentAt = sentAt;
        }
    }

    private final Consumer<String> sender;
    private final LongSupplier clock;
    private final List<Sent> waiting = new ArrayList<>();

    /** {@code sender} sends a command, given without its slash. */
    public SentCommands(Consumer<String> sender, LongSupplier clock) {
        this.sender = sender;
        this.clock = clock;
    }

    /**
     * Sends {@code command}. Its answer is up to {@code lines} lines that pass {@code isAnswer}, and
     * {@code onAnswer} gets each. If none comes, {@code onSilence} runs instead.
     */
    public void send(
            String command,
            Predicate<ChatLine> isAnswer,
            int lines,
            Consumer<ChatLine> onAnswer,
            Runnable onSilence) {
        waiting.add(new Sent(isAnswer, lines, onAnswer, onSilence, clock.getAsLong()));
        sender.accept(command);
    }

    /** Whether {@code line} answers a command from here, so that you never asked for it. */
    public boolean claims(ChatLine line) {
        for (Sent sent : waiting) {
            if (!sent.isAnswer.test(line)) continue;
            sent.answered = true;
            if (--sent.linesLeft == 0) waiting.remove(sent);
            sent.onAnswer.accept(line);
            return true;
        }
        return false;
    }

    /** Gives up on old commands. Call it every tick. */
    public void tick() {
        if (waiting.isEmpty()) return;
        long now = clock.getAsLong();
        List<Sent> unanswered = new ArrayList<>();
        for (Iterator<Sent> all = waiting.iterator(); all.hasNext(); ) {
            Sent sent = all.next();
            if (now - sent.sentAt <= ANSWERED_BY) continue;
            all.remove();
            if (!sent.answered) unanswered.add(sent);
        }
        unanswered.forEach(sent -> sent.onSilence.run());
    }
}
