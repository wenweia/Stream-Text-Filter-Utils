package net.wenweia.wynn.stfu.chat;

import static net.wenweia.wynn.stfu.Lines.SHORT_BADGE;
import static net.wenweia.wynn.stfu.Lines.badge;
import static net.wenweia.wynn.stfu.Lines.guild;
import static net.wenweia.wynn.stfu.Lines.line;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.wenweia.wynn.stfu.Lines;
import net.wenweia.wynn.stfu.config.Toggle;
import org.junit.jupiter.api.Test;

/** At least one line for each row that has a pattern, as Wynncraft sends it. */
class LineClassifierTest {

    private final LineClassifier classifier = new LineClassifier();

    private void assertRow(Toggle row, ChatLine line) {
        assertEquals(row, classifier.classify(line), line.text(ChatLine.Form.PLAIN));
    }

    private void assertRow(Toggle row, String text) {
        assertRow(row, line(text));
    }

    @Test
    void whatPlayersSay() {
        assertRow(Toggle.DIRECT_MESSAGES, Lines.directMessage("Alice", "Me", "hello"));
        assertRow(Toggle.SHOUTS, Lines.shout("Alice", "selling things"));
        assertRow(Toggle.LOCAL_CHAT, Lines.local("7", "Alice", "hi"));
        assertRow(Toggle.GHOST_CHAT, Lines.ghost("Alice", "hi"));
        assertRow(Toggle.PARTY_CHAT, "§e" + badge(0x05) + "Alice: §fready");
        assertRow(Toggle.PARTY_CHAT, "§e" + badge(0x05) + "§oNick§r§e: §fready");
        assertRow(Toggle.GUILD_CHAT, Lines.guildChat("Alice", "he rewarded 5 to me"));
        // Said by a person, but written by their mod for everyone at a war.
        assertRow(Toggle.GUILD_WARS, Lines.guildChat("Alice", "Ragni defense is Very High"));
        assertRow(Toggle.WYNN_STAFF_CHAT, "§2[Staff-Chat] §3[AOT] §bAlice: §fhello");
        // Nobody can pass for the system.
        assertRow(Toggle.LOCAL_CHAT, Lines.local("7", "Alice", "[Staff-Chat] hello"));
    }

    @Test
    void whatHappensInYourGuild() {
        assertRow(
                Toggle.GUILD_RAIDS,
                // Broken up to fit the chat window, as any line can be.
                guild(
                        "§eAlice§b, and §eBob§b finished §3The Canyon\n§b"
                                + SHORT_BADGE
                                + "§3Colossus§b and claimed §32x Aspects"));
        assertRow(
                Toggle.OBJECTIVE_COMPLETIONS,
                guild("§3Alice§b has finished their weekly objective."));
        assertRow(
                Toggle.OBJECTIVE_GOALS,
                guild("Only §32 days§b left to complete the §3Weekly Guild Objectives§b!"));
        assertRow(
                Toggle.GUILD_BANK,
                guild("§3Alice§b withdrew §e2x Rope§b from the Guild Bank (§3Everyone§b)"));
        assertRow(Toggle.GUILD_REWARDS, guild("§3Alice rewarded §e1024 Emeralds§3 to Bob"));
        assertRow(Toggle.GUILD_REWARDS, "§bYou have unclaimed guild rewards. §3Click here");
        assertRow(Toggle.GUILD_ROSTER, guild("§3Alice§b has joined the guild, say hello!"));
        assertRow(Toggle.ALLIANCES, guild("§3Alice§b formed an alliance with §3Some Guild"));
        assertRow(Toggle.GUILD_MILESTONES, guild("§3Alice§b has started boosting the guild"));
        assertRow(Toggle.TERRITORIES, guild("§3Alice§b changed 2 bonuses on §3Ragni"));
    }

    @Test
    void whatWynncraftSays() {
        assertRow(Toggle.PARTY_NOTICES, "§e" + badge(0x05) + "Alice has joined your party");
        assertRow(Toggle.PARTY_NOTICES, "   §eYou have been invited to join Alice's party!");
        assertRow(Toggle.HOUSING_VISITORS, "§eAlice is visiting this island. Say hi!");
        assertRow(Toggle.LOGIN_ANNOUNCEMENTS, "§f\uE01E §#e85abaffAlice§f §dhas just logged in!");
        assertRow(Toggle.SYSTEM_TIPS, "§#a0aec0ff" + badge(0x1B) + "Stuck? Use /kill!");
        assertRow(Toggle.WYNN_MOTDS, "\n   §6§lWelcome to Wynncraft!\n   §7text");
        assertRow(null, "§cThis world will restart in 5 minutes.");
    }

    @Test
    void theRewardsOfAWorldEventStay() {
        String event = "§#00bdbfff";
        assertRow(Toggle.WORLD_EVENTS, event + badge(0x0D) + "The Thing starts in 5m 0s!");
        assertRow(null, event + badge(0x0D) + "\uE060\uE046\uE03E\uE062");
        assertRow(null, event + SHORT_BADGE + "§7Event Completed");
        assertRow(null, event + SHORT_BADGE + "§a+15000 Experience Points");
        assertRow(null, event + SHORT_BADGE + "§7Claim your rewards at the chest!");
    }

    @Test
    void aThrownBombIsSevenLines() {
        List<ChatLine> bomb = Lines.bomb("Alice");
        ChatLine crate = Lines.store("§7Alice has gotten a §bThing§7 from their crate!");

        assertRow(Toggle.BOMBS_HERE, bomb.get(0));
        // Someone talking in between does not use up any of the seven.
        assertRow(Toggle.SHOUTS, Lines.shout("Bob", "hi"));
        bomb.stream().skip(1).forEach(line -> assertRow(Toggle.BOMBS_HERE, line));
        assertRow(null, crate);
        assertRow(Toggle.BOMBS_HERE, Lines.bombExpired("Alice"));
    }
}
