package net.wenweia.wynn.stfu.integrations.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import net.wenweia.wynn.stfu.Lines;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.util.SavedState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The command flips it, so one too many shows your viewers what it hides. */
class PersistStreamTest {

    @TempDir Path folder;

    private long now = 1_000_000;
    private long joinedAt = PersistStream.NOT_ON_WORLD;
    private boolean isOn;

    /** Whether Wynntils sees the server's bar. */
    private boolean barIsKnown = true;

    private boolean serverAnswers = true;

    private int sent;
    private PersistStream stream;

    @BeforeEach
    void start() {
        StfuConfig.load(folder.resolve("config.json")).set(Toggle.DISABLE_STFU, false);
        newSession();
    }

    private void newSession() {
        stream =
                new PersistStream(
                        command -> {
                            assertEquals("stream", command);
                            sent++;
                            flip();
                        },
                        () -> isOn && barIsKnown,
                        () -> joinedAt,
                        SavedState.load(folder.resolve("state.json")),
                        () -> "my-id",
                        () -> now);
    }

    private void flip() {
        isOn = !isOn;
        if (!serverAnswers) return;
        stream.observe(
                Lines.toggleReply(isOn ? "Streamer mode was enabled." : "Streamer mode disabled."));
    }

    /** The server says nothing when this switches it off. */
    private void changeWorlds() {
        joinedAt = PersistStream.NOT_ON_WORLD;
        run(2);
        isOn = false;
        joinedAt = now;
        run(30);
    }

    private void run(int seconds) {
        for (int i = 0; i < seconds; i++) {
            now += 1000;
            stream.tick();
        }
    }

    private void assertStream(boolean expected, int commandsSoFar) {
        assertEquals(expected, isOn);
        assertEquals(commandsSoFar, sent);
    }

    @Test
    void lastsUntilYouSwitchItOff() {
        changeWorlds();
        assertStream(false, 0);
        flip();
        changeWorlds();
        assertStream(true, 1);
        newSession();
        changeWorlds();
        assertStream(true, 2);

        flip();
        run(30);
        changeWorlds();
        assertStream(false, 2);
    }

    /** Such as after a world change that did not switch it off. */
    @Test
    void sendsAgainIfThatSwitchedItOff() {
        changeWorlds();
        flip();
        joinedAt = now;
        run(30);
        assertStream(true, 0);

        barIsKnown = false;
        joinedAt = now;
        run(30);
        assertStream(true, 2);
    }

    @Test
    void sendsOnlyOnceOnEachWorldWithoutAnAnswer() {
        changeWorlds();
        flip();
        barIsKnown = false;
        serverAnswers = false;
        changeWorlds();
        assertStream(true, 1);
    }
}
