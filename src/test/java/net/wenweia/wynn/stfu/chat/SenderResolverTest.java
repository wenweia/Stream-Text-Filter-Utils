package net.wenweia.wynn.stfu.chat;

import static net.wenweia.wynn.stfu.Lines.badge;
import static net.wenweia.wynn.stfu.Lines.line;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.wenweia.wynn.stfu.Lines;
import net.wenweia.wynn.stfu.domain.identity.Sender;
import org.junit.jupiter.api.Test;

class SenderResolverTest {

    @Test
    void whoALineIsFrom() {
        assertEquals(new Sender("Alice", "7"), Lines.directMessage("Alice", "Bob", "hi").sender());
        String fromAnotherWorld =
                "§#ddcc99ff"
                        + badge(0x07)
                        + "§8\uE060\uE043\uE030\uE051\uE062§f\uE013\uE000\uE021§#ddcc99ff"
                        + " §6Alice§#ddcc99ff \uE003 §7Bob:§#ddcc99ff §fhi";
        assertEquals(new Sender("Alice", "6"), line(fromAnotherWorld).sender());
        assertEquals(new Sender("Alice", "3"), Lines.local("3", "Alice", "hi").sender());
        assertEquals("Alice", Lines.shout("Alice", "Bob: hi").senderName());
        String login = "§f\uE01E §#e85abaffAlice§f §dhas just logged in!";
        assertEquals(new Sender("Alice", "#e85abaff"), line(login).sender());
    }

    /** Else a stranger could take a friend's name as a nickname and get past the filter. */
    @Test
    void aNicknameNeverPassesForAName() {
        assertEquals("Alice", Lines.directMessageFromNick("Bob", "Alice", "hi").senderName());
        String withoutRealName =
                "§#ddcc99ff" + badge(0x07) + "§7§oAlice§r§#ddcc99ff \uE003 §7Bob:§#ddcc99ff §fhi";
        assertNull(line(withoutRealName).senderName());
    }
}
