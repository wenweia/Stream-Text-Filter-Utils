package net.wenweia.wynn.stfu.domain.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import net.wenweia.wynn.stfu.Lines;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.config.ToggleGroup;
import net.wenweia.wynn.stfu.domain.identity.Names;
import net.wenweia.wynn.stfu.util.SavedState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Admin is staff, and Artist is in the content team. */
class AllowListTest {

    private static final ChatLine MESSAGE = Lines.directMessage("Admin", "Me", "hi");
    private static final ChatLine SHOUT = Lines.shout("Admin", "hi");

    @TempDir Path folder;

    private StfuConfig config;
    private boolean youAreStaff;
    private AllowList allowList;

    @BeforeEach
    void start() {
        Names.setMe("Me");
        config = StfuConfig.load(folder.resolve("config.json"));
        config.set(Toggle.DISABLE_STFU, false);
        SavedRanks ranks = new SavedRanks(new SavedState(), () -> 0);
        ranks.learn(Lines.local("6", "Admin", "hi").sender());
        ranks.learn(Lines.local("3", "Artist", "hi").sender());
        // Players choose which of their ranks to show, so grey takes nothing away.
        ranks.learn(MESSAGE.sender());
        allowList = new AllowList(null, ranks, () -> youAreStaff);
    }

    private void assertExempt(boolean expected, ChatLine line) {
        assertEquals(expected, allowList.exempts(line), line.text(ChatLine.Form.PLAIN));
    }

    @Test
    void staffGetPastEverything() {
        assertExempt(true, MESSAGE);
        assertExempt(true, SHOUT);
        assertExempt(false, Lines.directMessage("Artist", "Me", "hi"));
        // Wynncraft says this, not they.
        assertExempt(false, Lines.line("§f\uE014 §#d11111ffAdmin§r§f §7has just logged in!"));
    }

    /** Wynncraft exempts them from /ignore too. */
    @Test
    void theirDirectMessagesDoEvenWithTheirRowOff() {
        config.set(Toggle.ALLOW_STAFF, false);
        assertExempt(true, MESSAGE);
        assertExempt(false, SHOUT);
        youAreStaff = true;
        assertExempt(false, MESSAGE);
    }

    @Test
    void peopleYouAllow() {
        // Your guild, party and friends come from Wynntils, which does not run here.
        for (Toggle row : ToggleGroup.ALLOW.rows()) config.set(row, false);
        assertFalse(allowList.allows("Artist"));
        config.set(Toggle.ALLOW_CT, true);
        assertTrue(allowList.allows("Artist"));

        assertFalse(allowList.allows("Alice"));
        config.setCustomList(" @ALICE ,, bob_1");
        assertTrue(allowList.allows("Alice"));
        assertTrue(allowList.allows("Bob_1"));
        assertFalse(allowList.allows("Bob"));
    }
}
