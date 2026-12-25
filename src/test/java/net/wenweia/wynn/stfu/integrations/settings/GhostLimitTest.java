package net.wenweia.wynn.stfu.integrations.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.wenweia.wynn.stfu.Lines;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.chat.SentCommands;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.util.SavedState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GhostLimitTest {

    private static final Toggle ROW = Toggle.HIDE_GHOSTS;

    @TempDir Path folder;

    private final List<String> sent = new ArrayList<>();
    private boolean serverAnswers = true;
    private long now;
    private StfuConfig config;
    private SentCommands commands;
    private GhostLimit ghosts;

    @BeforeEach
    void start() {
        config = StfuConfig.load(folder.resolve("config.json"));
        config.set(Toggle.DISABLE_STFU, false);
        newSession();
    }

    private void newSession() {
        commands = new SentCommands(this::onServer, () -> now);
        SavedState state = SavedState.load(folder.resolve("state.json"));
        ghosts = new GhostLimit(commands, state, () -> "my-id", () -> true, () -> now);
    }

    private void onServer(String command) {
        sent.add(command);
        String limit = command.substring("toggle ghosts ".length());
        if (serverAnswers) assertTrue(commands.claims(answer(limit)));
    }

    private static ChatLine answer(String limit) {
        return Lines.toggleReply("Your ghost limit was set to " + limit + ".");
    }

    private void youSet(String limit) {
        assertFalse(commands.claims(answer(limit)));
        ghosts.observe(answer(limit));
    }

    private void run(int seconds) {
        for (int i = 0; i < seconds; i++) {
            now += 1000;
            commands.tick();
            ghosts.tick();
        }
    }

    private void switchRow(boolean on) {
        config.set(ROW, on);
        run(5);
    }

    @Test
    void givesBackWhatYouHad() {
        youSet("low");
        switchRow(true);
        newSession();
        run(5);
        assertEquals(List.of("toggle ghosts none"), sent);
        switchRow(false);
        assertEquals(List.of("toggle ghosts none", "toggle ghosts low"), sent);
    }

    @Test
    void givesBackAllIfItNeverSawWhatYouHad() {
        switchRow(true);
        switchRow(false);
        assertEquals(List.of("toggle ghosts none", "toggle ghosts all"), sent);
    }

    /** Else STFU would undo what you just did. */
    @Test
    void theRowFollowsWhenYouRunTheCommand() {
        youSet("none");
        assertTrue(config.isOn(ROW));
        youSet("medium");
        assertFalse(config.isOn(ROW));
        run(5);
        assertEquals(List.of(), sent);
    }

    @Test
    void triesAgainNowAndThenWithoutAnswers() {
        serverAnswers = false;
        switchRow(true);
        run(600);
        assertEquals(2, sent.size());
        run(600);
        assertEquals(3, sent.size());
    }
}
