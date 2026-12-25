package net.wenweia.wynn.stfu.util;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.wenweia.wynn.stfu.domain.identity.Accounts.Look;

/**
 * What STFU remembers between sessions that is not a setting, in {@code wynn-stfu-state.json}. Each
 * field belongs to the one class named beside it, which calls {@link #save()} after a change.
 */
public final class SavedState {

    /**
     * {@code SavedRanks}: lower-case real name, then the row that allows a rank, to when they were
     * last seen with that rank, in milliseconds.
     */
    public Map<String, Map<String, Long>> ranks = new HashMap<>();

    /** {@code ServerToggle}: account id, then command, to what the server last said. */
    public Map<String, Map<String, ServerSetting>> commands = new HashMap<>();

    /** {@code GhostLimit}: account id, to its {@code /toggle ghosts} setting. */
    public Map<String, Ghosts> ghosts = new HashMap<>();

    /** {@code PersistStream}: the ids of the accounts that want {@code /stream} on. */
    public Set<String> streaming = new HashSet<>();

    /** {@code BorrowedSettings}: setting to the value it had before STFU changed it. */
    public Map<String, Original> borrowed = new HashMap<>();

    /** {@code StreamHiderKey}: whether Stream Hider had never run here at some start of STFU. */
    public boolean streamHiderIsNew;

    /** {@code StreamHiderKey}: whether it has dealt with the key of the Stream Hider here. */
    public boolean streamHiderSeen;

    /** {@code Disguise}: the last main that your viewers saw, or null. */
    public Look main;

    /** What the server last said about one {@code /toggle} setting. Null means not known. */
    public static final class ServerSetting {
        /** Whether it is hidden now. */
        public Boolean hidden;

        /** Whether it was hidden before STFU took it over. Null while STFU has not. */
        public Boolean hiddenBefore;
    }

    /** How many player ghosts the server shows, in its own words, such as {@code all}. */
    public static final class Ghosts {
        /** What it last said. Null means not known. */
        public String limit;

        /** What to give back. Null while STFU has not changed it. */
        public String limitBefore;
    }

    /** A borrowed setting's value before STFU, and the value STFU gave it. */
    public record Original(String value, boolean userEdited, String applied) {}

    private transient JsonFile<SavedState> file;

    /** An empty state that is never written. */
    public SavedState() {}

    public static SavedState load(Path path) {
        JsonFile<SavedState> file = new JsonFile<>(path, SavedState.class, SavedState::new);
        SavedState state = file.load();
        state.file = file;
        if (state.ranks == null) state.ranks = new HashMap<>();
        if (state.commands == null) state.commands = new HashMap<>();
        if (state.ghosts == null) state.ghosts = new HashMap<>();
        if (state.streaming == null) state.streaming = new HashSet<>();
        if (state.borrowed == null) state.borrowed = new HashMap<>();
        return state;
    }

    public void save() {
        if (file != null) file.save(this);
    }
}
