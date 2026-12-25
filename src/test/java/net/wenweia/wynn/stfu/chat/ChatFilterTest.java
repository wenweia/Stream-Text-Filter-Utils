package net.wenweia.wynn.stfu.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wynntils.core.text.StyledText;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.wenweia.wynn.stfu.Lines;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.domain.identity.Names;
import net.wenweia.wynn.stfu.integrations.hooks.ModHooks;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Friend is allowed, Member is in the guild but not allowed, and Stranger is neither. Admin gets
 * past everything.
 */
class ChatFilterTest {

    @TempDir Path folder;

    private final List<ChatLine> shownLate = new ArrayList<>();
    private StfuConfig config;
    private ChatFilter filter;

    @BeforeEach
    void switchOn() {
        Names.setMe("Me");
        config = StfuConfig.load(folder.resolve("config.json"));
        config.set(Toggle.DISABLE_STFU, false);
        filter =
                new ChatFilter(
                        new SentCommands(command -> {}, () -> 0),
                        List.of(),
                        new ModHooks("vetsmod"::equals, "Member"::equals)::classify,
                        "Friend"::equals,
                        line -> "Admin".equals(line.senderName()),
                        line -> {},
                        shownLate::add);
    }

    private void assertHidden(ChatLine line) {
        assertTrue(filter.hides(line), line.text(ChatLine.Form.PLAIN));
    }

    private void assertShown(ChatLine line) {
        assertFalse(filter.hides(line), line.text(ChatLine.Form.PLAIN));
    }

    private static List<ChatLine> saidBy(String name) {
        return List.of(
                Lines.directMessage(name, "Me", "hi"),
                Lines.shout(name, "hi"),
                Lines.local("7", name, "hi"),
                Lines.ghost(name, "hi"));
    }

    @Test
    void peopleYouAllowGetPast() {
        saidBy("Stranger").forEach(this::assertHidden);
        saidBy("Friend").forEach(this::assertShown);
    }

    @Test
    void disableAllHidesThemToo() {
        config.set(Toggle.DISABLE_ALL, true);
        saidBy("Friend").forEach(this::assertHidden);
        assertHidden(Lines.guildChat("Friend", "hi"));
        // This waits for the late gate, after vetsmod has read it.
        assertShown(Lines.line("§7Some answer to a command"));
    }

    @Test
    void staffGetPastEverything() {
        saidBy("Admin").forEach(this::assertShown);
        config.set(Toggle.DISABLE_ALL, true);
        saidBy("Admin").forEach(this::assertShown);
    }

    /** vetsmod sends a staff message again if it does not see it arrive. */
    @Test
    void whatYouSendIsNeverHidden() {
        assertShown(Lines.directMessage("Me", "Member", "🔐 hi"));
        config.set(Toggle.DISABLE_ALL, true);
        assertShown(Lines.directMessage("Me", "Member", "🔐 hi"));
    }

    @Test
    void vetsmodsStaffMessagesHaveTheirOwnRow() {
        ChatLine message = Lines.directMessage("Member", "Me", "🔐 hi");
        assertHidden(message);
        // Direct Messages is still on, but vetsmod needs this one to draw its own.
        config.set(Toggle.GUILD_STAFF_CHAT, false);
        assertShown(message);
        // The mark does not get a stranger past the filter.
        assertHidden(Lines.directMessage("Stranger", "Me", "🔐 hi"));
    }

    @Test
    void yourOwnRaidsAndObjectivesStay() {
        String raid = "§b, and §eBob§b finished §3The Canyon Colossus§b and claimed §32x Aspects";
        assertHidden(Lines.guild("§eAlice" + raid));
        assertShown(Lines.guild("§eMe" + raid));
        assertHidden(Lines.guild("§3Alice§b has finished their weekly objective."));
        assertShown(Lines.guild("§3Me§b has finished their weekly objective."));
    }

    @Test
    void yourOwnBombsStay() {
        config.set(Toggle.BOMBS_HERE, true);
        Lines.bomb("Stranger").forEach(this::assertHidden);
        assertHidden(Lines.bombExpired("Stranger"));
        assertEquals(List.of(), shownLate);

        // Whose bomb it is comes in the second line, so the first is shown late.
        List<ChatLine> yours = Lines.bomb("Me");
        assertHidden(yours.get(0));
        yours.stream().skip(1).forEach(this::assertShown);
        assertEquals(List.of(yours.get(0)), shownLate);
        assertShown(Lines.bombExpired("Me"));
    }

    /** {@code lines} as Wynncraft breaks a tip up to fit the chat window. */
    private static ChatLine tip(String... lines) {
        return Lines.line(
                "§#a0aec0ff"
                        + Lines.badge(0x1B)
                        + String.join("\n§#a0aec0ff" + Lines.SHORT_BADGE, lines));
    }

    /** A tip that ends in "Click here", which opens {@code address}. */
    private static ChatLine tipWithLink(String text, String address) {
        ClickEvent open = new ClickEvent.OpenUrl(URI.create(address));
        MutableComponent line = tip(text + " ").component().copy();
        line.append(Component.literal("Click here").withStyle(style -> style.withClickEvent(open)));
        return Lines.line(StyledText.fromComponent(line));
    }

    /** The last few of each are made up. They stand for what Wynncraft may write one day. */
    @Test
    void advertsForTheStoreStay() {
        List<ChatLine> adverts =
                List.of(
                        tip(
                                "Purchase crates for cosmetic items like Weapon Skins,",
                                "Pets, Particle Effects, Hats and much more! Visit",
                                "§#77aefcffwynncraft.com/store§#a0aec0ff for more!"),
                        tip(
                                "§#43cce8ff§lBlack Friday Sale:§#a0aec0ff Up to 30% OFF on our",
                                "store! The event ends in §#43cce8ff3 days."),
                        tip("Fruma Double XP Weekend: XP Bombs will triple the XP rate"),
                        tip("We have these new cool crates, check the shop"),
                        tip("New Dragon mount! See store.wynncraft.com"),
                        tip("Claim a free pet with every purchase this weekend!"),
                        tipWithLink("New Dragon mount!", "https://wynncraft.com/store/mounts"));
        List<ChatLine> rest =
                List.of(
                        tip("You can travel between cities with fast travel!"),
                        tip(
                                "Looking to sell/buy something? Use the global Trade",
                                "Market found in most major towns! For more information, visit",
                                "wynncraft.com"),
                        tip(
                                "§#43cce8ff§lFestival of the Blizzard:§#a0aec0ff Grab 3 §ffree"
                                        + " Blizzard Crates",
                                "on our store at §#5198fcff§nwynncraft.com/store!"),
                        tip("Put your items up for sale on the Trade Market!"),
                        tipWithLink("Heroes Giveaway: $1500+ In Prizes!", "https://wynn.gg/heroes"),
                        Lines.shout("Stranger", "crates on sale at wynncraft.com/store"));
        for (boolean everything : new boolean[] {false, true}) {
            config.set(Toggle.DISABLE_ALL, everything);
            adverts.forEach(this::assertShown);
            rest.forEach(this::assertHidden);
        }
    }
}
