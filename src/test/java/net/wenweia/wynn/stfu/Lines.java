package net.wenweia.wynn.stfu;

import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.chat.type.RecipientType;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.Bootstrap;
import net.wenweia.wynn.stfu.chat.ChatLine;

/** Chat lines for tests, as Wynncraft sends them. All names are made up. */
public final class Lines {

    static {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final String STORE_COLOUR = "§#a0c84bff";

    private Lines() {}

    /** The glyphs at the start of a full badge, spacing included. */
    public static String badge(int number) {
        return "\uDAFF\uDFFC" + (char) (0xE000 + number) + "\uDAFF\uDFFF\uE002\uDAFF\uDFFE ";
    }

    /** The glyphs that stand for a badge on a line that follows another of its channel. */
    public static final String SHORT_BADGE = "\uDAFF\uDFFC\uE001\uDB00\uDC06 ";

    /** {@code text} has § codes. Its type is what Wynntils takes it for. */
    public static ChatLine line(String text) {
        return line(StyledText.fromString(text));
    }

    public static ChatLine line(StyledText text) {
        for (RecipientType type : RecipientType.values()) {
            if (type.matchPattern(text)) return new ChatLine(text, type);
        }
        return new ChatLine(text, RecipientType.INFO);
    }

    public static ChatLine directMessage(String from, String to, String text) {
        return line(
                "§#ddcc99ff"
                        + badge(0x07)
                        + "§7"
                        + from
                        + "§#ddcc99ff \uE003 §7"
                        + to
                        + ":§#ddcc99ff §f"
                        + text);
    }

    /** A direct message to "Me" from someone with a nickname. */
    public static ChatLine directMessageFromNick(String nick, String realName, String text) {
        String hover = "§f" + nick + "§7's real name is §f" + realName;
        HoverEvent showName = new HoverEvent.ShowText(StyledText.fromString(hover).getComponent());
        MutableComponent line = StyledText.fromString("§#ddcc99ff" + badge(0x07)).getComponent();
        line.append(
                StyledText.fromString("§7§o" + nick)
                        .getComponent()
                        .withStyle(style -> style.withHoverEvent(showName)));
        line.append(
                StyledText.fromString("§#ddcc99ff \uE003 §7Me:§#ddcc99ff §f" + text)
                        .getComponent());
        return line(StyledText.fromComponent(line));
    }

    private static final String WORLD = "\uE060\uE043\uE030\uE051\uE062§0\uE013\uE000\uE021";

    /** {@code colour} is the code of the speaker's rank, without its §. */
    public static ChatLine local(String colour, String name, String text) {
        return line(
                "§f\uE04D\uE040\uE060§r \uE011\u2064\u2064\uE013\u2064\u2064§"
                        + colour
                        + name
                        + ": §f"
                        + text);
    }

    /** What a player on another world says, as their ghost on yours. */
    public static ChatLine ghost(String name, String text) {
        return line(
                "§7\uE04D\uE040\uE060§r \uE011\u2064\u2064\uE013\u2064\u2064§7"
                        + name
                        + ": §f"
                        + text);
    }

    public static ChatLine shout(String name, String text) {
        return line(
                "§#bd45ffff"
                        + badge(0x15)
                        + name
                        + " "
                        + WORLD
                        + "§#bd45ffff shouts: §#fad9f7ff"
                        + text);
    }

    /** {@code text} starts after the badge. */
    public static ChatLine guild(String text) {
        return line("§b" + badge(0x06) + text);
    }

    /** What someone says in guild chat, which starts with the pill of their rank. */
    public static ChatLine guildChat(String name, String text) {
        return guild("\uE060\uE043\uE034\uE062§0\uE013\uE004§b §3" + name + ":§b " + text);
    }

    /** The seven lines of a thrown bomb. */
    public static List<ChatLine> bomb(String name) {
        String next = STORE_COLOUR + SHORT_BADGE;
        return Stream.of(
                        STORE_COLOUR + badge(0x14) + "§lLoot Bomb",
                        next + "§#ffd750ff" + name + "§7 has thrown a",
                        next + "§7Loot Bomb and everyone gets",
                        next + "§#ffd750ffdouble loot§7 for the next 20 minutes!",
                        next,
                        next + "§7§nThank " + name,
                        next)
                .map(Lines::line)
                .toList();
    }

    public static ChatLine bombExpired(String name) {
        return store("§#ffd750ff" + name + "§7's Loot Bomb has expired!");
    }

    /** A message from the store channel. {@code text} starts after the badge. */
    public static ChatLine store(String text) {
        return line(STORE_COLOUR + badge(0x14) + text);
    }

    public static ChatLine toggleReply(String text) {
        return line("§a" + badge(0x08) + text);
    }
}
