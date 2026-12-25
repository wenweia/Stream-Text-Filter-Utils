package net.wenweia.wynn.stfu.integrations.hooks;

import com.wynntils.handlers.chat.type.RecipientType;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.chat.LinePatterns;
import net.wenweia.wynn.stfu.config.Toggle;

/**
 * vetsmod's own chat. Its guild and Discord lines look like Wynncraft's guild chat, so {@link
 * LinePatterns} covers all but two kinds of them.
 */
final class VetsmodHook implements ModHook {

    /** Staff chat as vetsmod draws it: on the war channel, with a pill of its own. */
    private static final Pattern STAFF_CHAT =
            Pattern.compile("^§c" + LinePatterns.badge("06") + "\\uE010\\u2064");

    /** What honourary members say. */
    private static final Pattern HONOURARY_CHAT = Pattern.compile("^§9" + LinePatterns.badge("13"));

    /** What guild staff say to everyone, when it comes from Discord. In the game it is guild chat. */
    private static final Pattern ALERT =
            Pattern.compile("^§d\\uE015\\uE002(?:§l)? §5\\uE010\\u2064");

    private final Predicate<String> maybeGuildMember;

    VetsmodHook(Predicate<String> maybeGuildMember) {
        this.maybeGuildMember = maybeGuildMember;
    }

    @Override
    public Toggle classify(ChatLine line) {
        if (line.type() == RecipientType.PRIVATE) {
            // Staff chat arrives as direct messages, which vetsmod then draws in its own way. From
            // anyone outside the guild, the mark is only an attempt to get past the filter.
            boolean marked =
                    LinePatterns.STAFF_DIRECT_MESSAGE
                            .matcher(line.text(ChatLine.Form.PLAIN))
                            .find();
            return marked && maybeGuildMember.test(line.senderName())
                    ? Toggle.GUILD_STAFF_CHAT
                    : null;
        }
        String text = line.text(ChatLine.Form.UNWRAPPED);
        if (STAFF_CHAT.matcher(text).find()) return Toggle.GUILD_STAFF_CHAT;
        boolean guild = HONOURARY_CHAT.matcher(text).find() || ALERT.matcher(text).find();
        return guild ? Toggle.GUILD_CHAT : null;
    }
}
