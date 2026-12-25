package net.wenweia.wynn.stfu.integrations.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import net.wenweia.wynn.stfu.util.SavedState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StreamHiderKeyTest {

    private static final String KEY = "streamhider.toggleKey";

    @TempDir Path folder;

    private final FakeMods mods = new FakeMods();

    private void startGame(boolean streamHiderIsNew) {
        SavedState state = SavedState.load(folder.resolve("state.json"));
        if (streamHiderIsNew) state.streamHiderIsNew = true;
        StreamHiderKey.takeOff(mods, state);
    }

    @Test
    void aNewStreamHiderLosesItsKeyOnce() {
        mods.add(KEY, "F10");
        startGame(true);
        assertEquals("key.keyboard.unknown", mods.values().get(KEY));

        // Chosen again, in Stream Hider's settings.
        mods.settings.get(KEY).set("F10");
        startGame(true);
        assertEquals("F10", mods.values().get(KEY));
    }

    @Test
    void oneThatWasThereFirstKeepsIt() {
        mods.add(KEY, "F10");
        startGame(false);
        startGame(true);
        assertEquals("F10", mods.values().get(KEY));
    }
}
