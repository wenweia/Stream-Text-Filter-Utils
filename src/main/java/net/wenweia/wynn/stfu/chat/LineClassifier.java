package net.wenweia.wynn.stfu.chat;

import net.wenweia.wynn.stfu.config.Toggle;

/** Says which row a line belongs to. It must see every line, in order. */
final class LineClassifier {

    private static final int LINES_AFTER_BOMB_HEADER = 6;

    private int bombLinesLeft;

    /** The row that hides lines like this one, or null for a line that no row covers. */
    Toggle classify(ChatLine line) {
        for (LinePatterns.Rule rule : LinePatterns.RULES) {
            if (!rule.matches(line)) continue;
            if (rule == LinePatterns.BOMB_THROWN) bombLinesLeft = LINES_AFTER_BOMB_HEADER;
            return rule.row();
        }
        if (bombLinesLeft > 0
                && line.text(ChatLine.Form.RAW).startsWith(LinePatterns.STORE_COLOUR)) {
            bombLinesLeft--;
            return Toggle.BOMBS_HERE;
        }
        return null;
    }
}
