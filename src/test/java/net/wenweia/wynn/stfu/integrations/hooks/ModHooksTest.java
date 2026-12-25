package net.wenweia.wynn.stfu.integrations.hooks;

import static net.wenweia.wynn.stfu.Lines.badge;
import static net.wenweia.wynn.stfu.Lines.line;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.wynntils.models.guild.type.GuildRank;
import net.wenweia.wynn.stfu.Lines;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.Toggle;
import org.junit.jupiter.api.Test;

class ModHooksTest {

    private static void assertRow(Toggle row, ChatLine line) {
        ModHooks hooks = new ModHooks("vetsmod"::equals, name -> true);
        assertEquals(row, hooks.classify(line), line.text(ChatLine.Form.PLAIN));
    }

    @Test
    void theLinesOfOtherMods() {
        assertRow(Toggle.GUILD_STAFF_CHAT, line("§c" + badge(0x06) + "\uE010\u2064 text"));
        assertRow(Toggle.GUILD_CHAT, line("§9" + badge(0x13) + "Alice: text"));
        String alert = " §5\uE010\u2064\uE00F\uE012§f§d: war";
        assertRow(Toggle.GUILD_CHAT, line("§d\uE015\uE002" + alert));
        assertRow(Toggle.GUILD_CHAT, line("§d\uE015\uE002§l" + alert));
        assertRow(Toggle.MOD_MOTDS, line("§aA new version of WynnExtras is\navailable: §b1.2.3"));
        // Nobody can hide what they say behind one of those.
        assertRow(null, Lines.guildChat("Alice", "New version available: "));
    }

    private static void assertLocked(
            boolean expected, String yourGuild, GuildRank yourRank, String installed) {
        new ModHooks(installed::equals, name -> true).describe(() -> yourGuild, () -> yourRank);
        assertEquals(expected, RowNotes.lockOf(Toggle.GUILD_STAFF_CHAT) != null);
    }

    @Test
    void onlyStaffOfTheGuildCanUseTheRowForItsStaffChat() {
        assertLocked(false, "Returners", GuildRank.STRATEGIST, "vetsmod");
        assertLocked(true, "Returners", GuildRank.CAPTAIN, "vetsmod");
        assertLocked(true, "Some Guild", GuildRank.CHIEF, "vetsmod");
        assertLocked(true, "Some Guild", GuildRank.CHIEF, "no mod");
        // Not known yet, so nobody is locked out by mistake.
        assertLocked(false, "Returners", null, "vetsmod");
        assertLocked(false, "", null, "vetsmod");
    }
}
