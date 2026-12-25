package net.wenweia.wynn.stfu.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.wenweia.wynn.stfu.config.ToggleGroup.State;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ToggleTest {

    @TempDir Path folder;

    private Path file;
    private StfuConfig config;

    @BeforeEach
    void freshInstall() {
        file = folder.resolve("wynn-stfu.json");
        config = StfuConfig.load(file);
    }

    @Test
    void doesNothingUntilSwitchedOn() {
        for (Toggle row : Toggle.values()) assertFalse(row.isActive(), row.name());
        config.flip(Toggle.DISABLE_STFU);
        assertTrue(Toggle.SHOUTS.isActive());
        assertFalse(Toggle.GUILD_CHAT.isActive());
    }

    @Test
    void clickingAGroupComesBackToYourMix() {
        config.flip(Toggle.GUILD_BANK);
        ToggleGroup.GUILD.click(config);
        assertEquals(State.ON, ToggleGroup.GUILD.state(config));
        ToggleGroup.GUILD.click(config);
        assertEquals(State.OFF, ToggleGroup.GUILD.state(config));

        // Another start of the game does not lose it.
        config = StfuConfig.load(file);
        assertEquals(State.OFF, ToggleGroup.GUILD.state(config));
        ToggleGroup.GUILD.click(config);
        for (Toggle row : ToggleGroup.GUILD.rows()) {
            boolean expected = row.onByDefault && row != Toggle.GUILD_BANK;
            assertEquals(expected, config.isOn(row), row.name());
        }
    }

    @Test
    void aGroupIgnoresItsLockedRows() {
        RowNotes.registerLock(Toggle.WYNN_STAFF_CHAT, () -> "You are not staff.");
        try {
            config.flip(Toggle.GUILD_STAFF_CHAT);
            assertEquals(State.OFF, ToggleGroup.STAFF.state(config));
            ToggleGroup.STAFF.click(config);
            assertEquals(State.ON, ToggleGroup.STAFF.state(config));
        } finally {
            RowNotes.registerLock(Toggle.WYNN_STAFF_CHAT, () -> null);
        }
    }

    /** STFU reads it before the game has a window, so a throw here would stop the game. */
    @Test
    void aBrokenFileIsKeptAside() throws IOException {
        Files.writeString(file, "{ \"rows\": ");
        assertTrue(StfuConfig.load(file).isOn(Toggle.SHOUTS));
        assertTrue(Files.exists(folder.resolve("wynn-stfu.json.broken")));
    }
}
