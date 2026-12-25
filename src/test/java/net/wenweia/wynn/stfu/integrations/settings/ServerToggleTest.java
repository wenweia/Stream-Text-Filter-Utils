package net.wenweia.wynn.stfu.integrations.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import net.wenweia.wynn.stfu.Lines;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.chat.SentCommands;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.util.SavedState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** With the row for guild wars, as all of these work the same. */
class ServerToggleTest {

    private static final Toggle ROW = Toggle.GUILD_WARS;

    @TempDir Path folder;

    private long now;

    /** What the server has. The command flips it. */
    private boolean hidden;

    private boolean serverAnswers = true;

    /** Whether each answer reads as shown, such as after Wynncraft changed the wording. */
    private boolean misread;

    private int sent;

    private StfuConfig config;
    private SentCommands commands;
    private List<ServerToggle> toggles;

    @BeforeEach
    void start() {
        config = StfuConfig.load(folder.resolve("config.json"));
        config.set(Toggle.BOMB_BELLS, false);
        config.set(Toggle.FRIEND_MOVEMENT, false);
        newSession();
    }

    private void newSession() {
        commands = new SentCommands(this::onServer, () -> now);
        SavedState state = SavedState.load(folder.resolve("state.json"));
        toggles = ServerToggle.all(commands, state, () -> "my-id", () -> true, () -> now);
    }

    private void onServer(String command) {
        assertEquals("toggle war", command);
        sent++;
        if (serverAnswers) assertTrue(commands.claims(flip()), "you never asked for that line");
    }

    /** The server's answer, word for word. */
    private ChatLine flip() {
        hidden = !hidden && !misread;
        return Lines.toggleReply(
                hidden
                        ? "You can no longer see war messages and be pulled to\n§a"
                                + Lines.SHORT_BADGE
                                + "wars!"
                        : "You can now join wars once again!");
    }

    private void observe(ChatLine line) {
        assertFalse(commands.claims(line));
        toggles.forEach(toggle -> toggle.observe(line));
    }

    private void run(int seconds) {
        for (int i = 0; i < seconds; i++) {
            now += 1000;
            commands.tick();
            toggles.forEach(ServerToggle::tick);
        }
    }

    private void switchStfu(boolean on) {
        config.set(Toggle.DISABLE_STFU, !on);
        run(5);
    }

    private void assertServer(boolean isHidden, int commandsSoFar) {
        assertEquals(isHidden, hidden);
        assertEquals(commandsSoFar, sent);
    }

    @Test
    void flipsTheSettingOnceAndGivesItBack() {
        run(5);
        assertServer(false, 0);
        switchStfu(true);
        assertServer(true, 1);
        newSession();
        run(5);
        assertServer(true, 1);
        switchStfu(false);
        assertServer(false, 2);
    }

    @Test
    void whatYouHadHiddenBeforeStaysHidden() {
        hidden = true;
        switchStfu(true);
        // Only the answer tells what it was, so the first command showed it.
        assertServer(true, 2);
        switchStfu(false);
        assertServer(true, 2);
    }

    /** Else STFU would undo what you just did. */
    @Test
    void theRowFollowsWhenYouRunTheCommand() {
        switchStfu(true);
        observe(flip());
        run(5);
        assertFalse(config.isOn(ROW));
        assertServer(false, 1);
        observe(flip());
        run(5);
        assertTrue(config.isOn(ROW));
        assertServer(true, 1);
    }

    @Test
    void triesAgainEverLessOftenWithoutAnswers() {
        serverAnswers = false;
        switchStfu(true);
        run(200);
        assertEquals(2, sent, "an even number, so nothing changed");
        assertNotNull(RowNotes.of(ROW));
        run(1800);
        assertEquals(6, sent);
        serverAnswers = true;
        run(3600);
        assertServer(true, 7);
    }

    @Test
    void givesUpWhenTheAnswersNeverFit() {
        misread = true;
        switchStfu(true);
        run(3600);
        assertEquals(2, sent);
    }

    @Test
    void readsEveryWayToAnswer() {
        config.set(Toggle.DISABLE_STFU, false);
        observe(Lines.toggleReply("You will now no longer see friend popups!"));
        assertTrue(config.isOn(Toggle.FRIEND_MOVEMENT));
        observe(Lines.toggleReply("You can now see friend popups again!"));
        assertFalse(config.isOn(Toggle.FRIEND_MOVEMENT));
        // Another setting, and someone who only says so.
        observe(Lines.toggleReply("You can now see player outlines!"));
        observe(Lines.local("7", "Alice", "You can now join wars once again!"));
        assertTrue(config.isOn(ROW));
    }
}
