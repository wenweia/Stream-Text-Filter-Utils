package net.wenweia.wynn.stfu.chat;

import java.util.function.Consumer;

/**
 * Tells the bombs that you throw from the rest. A thrown bomb is seven lines, and only the second one
 * says who threw it. So the first is held back until then, and shown late if the bomb is yours.
 */
final class OwnBombs {

    private final Consumer<ChatLine> show;

    private ChatLine firstLine;
    private boolean yours;

    /** {@code show} puts a line that was hidden on the screen after all. */
    OwnBombs(Consumer<ChatLine> show) {
        this.show = show;
    }

    /** Whether {@code line} is about a bomb of yours. It must see every line about a bomb, in order. */
    boolean contain(ChatLine line) {
        if (LinePatterns.BOMB_EXPIRED.matches(line)) return SenderResolver.namesYou(line);
        if (LinePatterns.BOMB_THROWN.matches(line)) {
            firstLine = line;
            yours = false;
        } else if (firstLine != null) {
            yours = SenderResolver.namesYou(line);
            if (yours) show.accept(firstLine);
            firstLine = null;
        }
        return yours;
    }
}
