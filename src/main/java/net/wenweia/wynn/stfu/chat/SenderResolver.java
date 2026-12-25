package net.wenweia.wynn.stfu.chat;

import com.wynntils.core.text.StyledTextPart;
import com.wynntils.core.text.type.StyleType;
import com.wynntils.handlers.chat.type.RecipientType;
import com.wynntils.utils.mc.StyledTextUtils;
import com.wynntils.utils.type.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.wenweia.wynn.stfu.domain.identity.Names;
import net.wenweia.wynn.stfu.domain.identity.Sender;
import net.wenweia.wynn.stfu.util.LogOnce;

/** Works out who a line is from. */
final class SenderResolver {

    private SenderResolver() {}

    /** The sender, or null if the line is not from a player or cannot be read. */
    static Sender resolve(ChatLine line) {
        Pattern pattern = LinePatterns.SENDERS.get(line.type());
        if (pattern == null) return null;
        Matcher matcher = pattern.matcher(line.text(ChatLine.Form.UNWRAPPED));
        if (!matcher.find()) {
            // Most INFO lines are from nobody. In the other types, someone is always speaking.
            if (line.type() != RecipientType.INFO) {
                LogOnce.warn("Cannot read who a " + line.type() + " line is from");
            }
            return null;
        }
        // A nickname carries the real name in its hover text. One without it stays unreadable,
        // because anyone can take the name of someone you allow as a nickname.
        Pair<String, String> real = StyledTextUtils.extractNameAndNick(partsBeforeArrow(line));
        String name = null;
        if (real != null) {
            name = real.a();
        } else if (matcher.group("nick") == null) {
            name = matcher.group("name");
        }
        return new Sender(name == null ? null : name.strip(), matcher.group("colour"));
    }

    /** Whether your name is anywhere in {@code line}, as itself or behind a nickname. */
    static boolean namesYou(ChatLine line) {
        for (StyledTextPart part : line.unwrapped()) {
            Pair<String, String> real = StyledTextUtils.extractNameAndNick(List.of(part));
            String name = real == null ? part.getString(null, StyleType.NONE).strip() : real.a();
            if (Names.isMe(name)) return true;
        }
        return false;
    }

    private static List<StyledTextPart> partsBeforeArrow(ChatLine line) {
        List<StyledTextPart> parts = new ArrayList<>();
        boolean direct = line.type() == RecipientType.PRIVATE;
        for (StyledTextPart part : line.unwrapped()) {
            if (direct && part.getString(null, StyleType.NONE).contains(LinePatterns.ARROW)) break;
            parts.add(part);
        }
        return parts;
    }
}
