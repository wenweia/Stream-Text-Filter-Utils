package net.wenweia.wynn.stfu.integrations.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wynntils.core.persisted.config.Config;
import com.wynntils.features.chat.MessageFilterFeature;
import com.wynntils.features.embellishments.WynntilsCosmeticsFeature;
import com.wynntils.features.redirects.ChatRedirectFeature;
import com.wynntils.features.wynntils.BetaWarningFeature;
import com.wynntils.features.wynntils.UpdatesFeature;
import com.wynntils.features.wynntils.WynntilsHintMessagesFeature;
import com.wynntils.overlays.minimap.CoordinatesOverlay;
import com.wynntils.utils.EnumUtils;
import java.lang.reflect.ParameterizedType;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.integrations.settings.BorrowedSettings.Loan;
import net.wenweia.wynn.stfu.util.SavedState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BorrowedSettingsTest {

    private static final String BANK = "ChatRedirectFeature.guildBank";

    /** The one that you have set yourself. */
    private static final String LOGINS = "ChatRedirectFeature.loginAnnouncements";

    @TempDir Path folder;

    private final FakeMods mods = new FakeMods();
    private Map<String, String> yours;
    private StfuConfig config;
    private BorrowedSettings borrowed;

    @BeforeEach
    void start() {
        config = StfuConfig.load(folder.resolve("config.json"));
        mods.settings.get(LOGINS).set("keep");
        yours = mods.values();
        newSession();
    }

    private void newSession() {
        SavedState state = SavedState.load(folder.resolve("state.json"));
        borrowed = new BorrowedSettings(mods, state, List::of);
        borrowed.tick();
    }

    private void switchStfu(boolean on) {
        config.set(Toggle.DISABLE_STFU, !on);
        borrowed.tick();
    }

    private void assertBorrowed() {
        assertEquals("hide", mods.values().get(LOGINS));
        assertEquals("hide", mods.values().get(BANK));
        assertEquals("false", mods.values().get("vetsmod.printMOTD"));
    }

    @Test
    void switchingStfuOffGivesEverythingBack() {
        assertEquals(yours, mods.values());
        switchStfu(true);
        assertBorrowed();
        switchStfu(false);
        assertEquals(yours, mods.values());
        assertTrue(mods.settings.get(LOGINS).userEdited);
        assertFalse(mods.settings.get(BANK).userEdited, "you never set it");
    }

    @Test
    void closingTheGameDoesToo() {
        switchStfu(true);
        borrowed.giveAllBack();
        assertEquals(yours, mods.values());
        newSession();
        assertBorrowed();
    }

    @Test
    void aCrashLosesNothing() {
        switchStfu(true);
        newSession();
        switchStfu(false);
        assertEquals(yours, mods.values());
    }

    @Test
    void aValueYouChangeMeanwhileStays() {
        switchStfu(true);
        mods.settings.get(BANK).set("keep");
        newSession();
        assertEquals("keep", mods.values().get(BANK));
        switchStfu(false);
        assertEquals("keep", mods.values().get(BANK));
    }

    /** Fails the build when an update of Wynntils renames something. */
    @Test
    void wynntilsHasEverySetting() throws NoSuchFieldException {
        List<Class<?>> owners =
                List.of(
                        ChatRedirectFeature.class,
                        MessageFilterFeature.class,
                        BetaWarningFeature.class,
                        UpdatesFeature.class,
                        WynntilsHintMessagesFeature.class,
                        WynntilsCosmeticsFeature.class,
                        CoordinatesOverlay.class);
        List<Loan> loans = new ArrayList<>(BorrowedSettings.TABLE);
        loans.add(new Loan(Disguise.WYNNTILS_CAPE, "false", Set.of()));
        for (Loan loan : loans) {
            String[] id = loan.setting().split("\\.");
            // The ids of the other mods.
            if (List.of("vetsmod", "streamhider", "oneconfig", "wynnhidepet").contains(id[0]))
                continue;
            Class<?> owner =
                    owners.stream()
                            .filter(each -> each.getSimpleName().equals(id[0]))
                            .findFirst()
                            .orElseThrow();
            // Every feature has this one from the class Feature, and every overlay from Overlay.
            if (id[1].equals("userEnabled")) owner = owner.getSuperclass();
            var field = owner.getDeclaredField(id[1]);
            assertEquals(Config.class, field.getType(), loan.setting());
            var type = ((ParameterizedType) field.getGenericType()).getActualTypeArguments()[0];
            assertTrue(valuesOf((Class<?>) type).contains(loan.value()), loan.setting());
        }
    }

    private static List<String> valuesOf(Class<?> type) {
        if (type == Boolean.class) return List.of("true", "false");
        return Arrays.stream(type.getEnumConstants())
                .map(value -> EnumUtils.toJsonFormat((Enum<?>) value))
                .toList();
    }
}
