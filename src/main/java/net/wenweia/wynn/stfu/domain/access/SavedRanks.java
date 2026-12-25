package net.wenweia.wynn.stfu.domain.access;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import net.wenweia.wynn.stfu.chat.LinePatterns;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.domain.identity.Sender;
import net.wenweia.wynn.stfu.util.SavedState;

/**
 * Remembers who is staff, content team or media, from the colour of their name. Players choose which
 * of their ranks to show, so another colour says nothing, and never takes a rank away.
 */
public final class SavedRanks {

    private static final long KEPT_FOR = TimeUnit.DAYS.toMillis(90);

    /** How old a date may get before seeing someone again is worth writing the file. */
    private static final long REFRESHED_AFTER = TimeUnit.DAYS.toMillis(1);

    private final SavedState state;
    private final LongSupplier clock;

    public SavedRanks(SavedState state, LongSupplier clock) {
        this.state = state;
        this.clock = clock;
        long now = clock.getAsLong();
        state.ranks.values().forEach(seen -> seen.values().removeIf(at -> now - at > KEPT_FOR));
        state.ranks.values().removeIf(Map::isEmpty);
    }

    /** Remembers the rank of {@code sender}, who may be null, if their name shows one. */
    public void learn(Sender sender) {
        if (sender == null || sender.name() == null) return;
        Toggle rank = LinePatterns.RANK_COLOURS.get(sender.colour());
        if (rank == null) return;
        if (!has(sender.name(), rank, REFRESHED_AFTER)) learn(sender.name(), rank);
    }

    /** Remembers that {@code name} has the rank that {@code rank} stands for. */
    public void learn(String name, Toggle rank) {
        state.ranks
                .computeIfAbsent(key(name), key -> new HashMap<>())
                .put(rank.name(), clock.getAsLong());
        state.save();
    }

    /** Whether {@code name} was seen with the rank that {@code rank} stands for. */
    public boolean has(String name, Toggle rank) {
        return has(name, rank, KEPT_FOR);
    }

    /** The same, but only in the last {@code within} milliseconds. */
    public boolean has(String name, Toggle rank, long within) {
        Long lastSeen = state.ranks.getOrDefault(key(name), Map.of()).get(rank.name());
        return lastSeen != null && clock.getAsLong() - lastSeen <= within;
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
