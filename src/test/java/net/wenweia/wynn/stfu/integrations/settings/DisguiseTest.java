package net.wenweia.wynn.stfu.integrations.settings;

import static net.minecraft.world.entity.player.PlayerModelType.SLIM;
import static net.minecraft.world.entity.player.PlayerModelType.WIDE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.domain.access.SavedRanks;
import net.wenweia.wynn.stfu.domain.identity.Accounts.Look;
import net.wenweia.wynn.stfu.domain.identity.Names;
import net.wenweia.wynn.stfu.util.SavedState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** You play on Alt. */
class DisguiseTest {

    private static final Look MAIN =
            new Look(new UUID(0, 1), "Main", WIDE, "main's skin", "main's cape");
    private static final Look OTHER = new Look(new UUID(0, 2), "Other", SLIM, "other's skin", null);

    private static final String WIDE_SKIN = "skin_overrides.skin_overrides/alt-id.wide.png";
    private static final String SLIM_SKIN = "skin_overrides.skin_overrides/alt-id.slim.png";
    private static final String LIBRARY_SKIN = "skin_overrides.skin_overrides/alt-id.txt";
    private static final String CAPE = "skin_overrides.cape_overrides/alt-id.png";
    private static final String LIBRARY_CAPE = "skin_overrides.cape_overrides/alt-id.txt";
    private static final String CAPE_SHOWS = "minecraft.cape";

    @TempDir Path folder;

    private final FakeMods mods = new FakeMods();
    private final List<String> askedMojang = new ArrayList<>();
    private List<String> installed = List.of("streamhider", "skin_overrides");
    private CompletableFuture<Look> look = CompletableFuture.completedFuture(MAIN);
    private CompletableFuture<String> rank = CompletableFuture.completedFuture("Media");
    private long now;
    private Map<String, String> yours;
    private StfuConfig config;
    private BorrowedSettings borrowed;

    @BeforeEach
    void start() {
        Names.setMe("Alt");
        mods.add("streamhider.nameMode", "REAL_NAME");
        mods.add("streamhider.customName", "You");
        mods.add("streamhider.ownSkin", "REAL");
        mods.add(WIDE_SKIN, "");
        mods.add(SLIM_SKIN, "");
        mods.add(LIBRARY_SKIN, "a skin you chose");
        mods.add(CAPE, "a cape you chose");
        mods.add(LIBRARY_CAPE, "");
        mods.add(CAPE_SHOWS, "true");
        mods.add(Disguise.WYNNTILS_CAPE, "true");
        mods.settings.get("streamhider.hideCoordinates").set("true");
        yours = mods.values();
        config = StfuConfig.load(folder.resolve("config.json"));
        // So that only the disguise changes anything.
        for (Toggle row : Toggle.values()) config.set(row, false);
        newSession();
    }

    private void newSession() {
        SavedState state = SavedState.load(folder.resolve("state.json"));
        Disguise disguise =
                new Disguise(
                        mods,
                        installed::contains,
                        () -> "alt-id",
                        state,
                        new SavedRanks(state, () -> now),
                        name -> {
                            askedMojang.add(name);
                            return look;
                        },
                        id -> rank,
                        () -> now);
        borrowed = new BorrowedSettings(mods, state, disguise::loans);
    }

    private void waitFor(int milliseconds) {
        for (int i = 0; i < milliseconds; i += 50) {
            now += 50;
            borrowed.tick();
        }
    }

    private void disguiseAs(String name) {
        config.setMainName(name);
        config.set(Toggle.DISGUISE, true);
        waitFor(1100);
    }

    private void assertShows(Look main) {
        Map<String, String> expected = new HashMap<>(yours);
        expected.put("streamhider.enabled", "true");
        expected.put("streamhider.activation", "ALWAYS");
        expected.put("streamhider.nameMode", "CUSTOM");
        expected.put("streamhider.customName", main.name());
        expected.put("streamhider.ownSkin", "OFF");
        // Stream Hider would hide these too. They have a row of their own.
        expected.put("streamhider.hideCoordinates", "false");
        expected.put("streamhider.hideDebugLocation", "false");
        expected.put(Disguise.WYNNTILS_CAPE, "false");
        // Skin overrides takes any of these files, so only one may be left.
        expected.put(LIBRARY_SKIN, "");
        expected.put(main.shape() == WIDE ? WIDE_SKIN : SLIM_SKIN, main.skin());
        if (main.cape() == null) expected.put(CAPE_SHOWS, "false");
        else expected.put(CAPE, main.cape());
        assertEquals(expected, mods.values());
    }

    private void assertNotDisguised() {
        assertEquals(yours, mods.values());
    }

    private static void assertNote(String part) {
        String note = RowNotes.of(Toggle.DISGUISE);
        assertTrue(note != null && note.contains(part), String.valueOf(note));
    }

    @Test
    void onAndOff() {
        disguiseAs("Main");
        assertShows(MAIN);
        assertNull(RowNotes.of(Toggle.DISGUISE));
        config.set(Toggle.DISABLE_STFU, true);
        waitFor(50);
        assertNotDisguised();
    }

    @Test
    void onlyAsSomeoneWithTheMediaRank() {
        rank = CompletableFuture.completedFuture("Player");
        disguiseAs("Main");
        assertNotDisguised();
        assertNote("Main isn't a Media account.");
    }

    /** Else each letter would ask Mojang, and could be the name of someone else. */
    @Test
    void waitsUntilTheNameIsTyped() {
        config.set(Toggle.DISGUISE, true);
        for (String part : List.of("M", "Ma", "Mai", "Main")) {
            config.setMainName(part);
            waitFor(300);
        }
        assertNotDisguised();
        waitFor(1000);
        assertShows(MAIN);
        assertEquals(List.of("Main"), askedMojang);
    }

    /** Your viewers never see Alt in between. */
    @Test
    void fromOneMainToAnother() {
        disguiseAs("Main");
        look = new CompletableFuture<>();
        rank = new CompletableFuture<>();
        config.setMainName("Other");
        waitFor(1100);
        assertShows(MAIN);
        look.complete(OTHER);
        waitFor(50);
        assertShows(MAIN);
        rank.complete("Media");
        waitFor(50);
        assertShows(OTHER);

        config.set(Toggle.DISGUISE, false);
        waitFor(50);
        assertNotDisguised();
    }

    @Test
    void theNextStartWaitsForNobody() {
        disguiseAs("Main");
        borrowed.giveAllBack();
        assertNotDisguised();

        look = new CompletableFuture<>();
        rank = new CompletableFuture<>();
        newSession();
        waitFor(50);
        assertShows(MAIN);
    }

    /** The skin becomes a default one, because Alt's own would show who it is. */
    @Test
    void withStreamHiderAlone() {
        installed = List.of("streamhider");
        newSession();
        disguiseAs("Main");
        assertEquals("Main", mods.values().get("streamhider.customName"));
        assertEquals("DEFAULT", mods.values().get("streamhider.ownSkin"));
        assertNote("not installed: skin overrides");
    }

    /** Else a state file from someone else could overwrite any file of yours. */
    @Test
    void touchesNoOtherFiles() {
        for (String file : List.of(WIDE_SKIN, SLIM_SKIN, LIBRARY_SKIN, CAPE, LIBRARY_CAPE)) {
            assertTrue(InstalledMods.isOverrideFile(file.substring("skin_overrides.".length())));
        }
        for (String file :
                List.of(
                        "skin_overrides/../a.txt",
                        "../skin_overrides/a.txt",
                        "C:/a.txt",
                        "/a.txt")) {
            assertFalse(InstalledMods.isOverrideFile(file), file);
        }
    }

    @Test
    void saysSoWhenYourViewersSeeAlt() {
        disguiseAs("Main");
        // Stream Hider has a key for this.
        mods.settings.get("streamhider.enabled").set("false");
        waitFor(250);
        assertNote("Not fully disguised.");
    }
}
