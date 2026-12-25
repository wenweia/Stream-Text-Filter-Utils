package net.wenweia.wynn.stfu.domain.access;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.wenweia.wynn.stfu.domain.identity.Names;
import net.wenweia.wynn.stfu.util.Question;

/**
 * Who is in your guild. Wynntils asks Wynncraft only once, and not at all if you switched that off.
 * So if its list stays empty, STFU asks Wynncraft itself.
 */
final class GuildMembers {

    /** How long Wynntils has to fill its list. */
    private static final long WYNNTILS_ANSWERS_BY = TimeUnit.SECONDS.toMillis(15);

    private final Supplier<String> guild;
    private final Supplier<? extends Collection<String>> wynntils;
    private final Question<List<String>> wynncraft;
    private final LongSupplier clock;

    private long emptySince = -1;

    /** What Wynncraft said, and about which guild. */
    private List<String> fetched = List.of();

    private String fetchedOf = "";

    /**
     * {@code guild} is the name of your guild, or empty if you have none. {@code wynntils} is the
     * list that Wynntils has. {@code fetch} takes the name of a guild.
     */
    GuildMembers(
            Supplier<String> guild,
            Supplier<? extends Collection<String>> wynntils,
            Function<String, CompletableFuture<List<String>>> fetch,
            LongSupplier clock) {
        this.guild = guild;
        this.wynntils = wynntils;
        this.wynncraft = new Question<>(fetch, clock);
        this.clock = clock;
    }

    /** Asks Wynncraft if that is needed. Call it every tick on a world. */
    void tick() {
        String name = guild.get();
        if (!name.equals(fetchedOf)) {
            fetched = List.of();
            fetchedOf = name;
            emptySince = -1;
        }
        if (name.isEmpty() || known()) return;
        long now = clock.getAsLong();
        if (emptySince < 0) emptySince = now;
        if (now - emptySince < WYNNTILS_ANSWERS_BY) return;
        List<String> answer = wynncraft.about(name);
        if (answer != null) fetched = answer;
    }

    /** Both lists count: someone who joins now gets into that of Wynntils, even if it was empty. */
    boolean has(String name) {
        return Names.contains(wynntils.get(), name) || Names.contains(fetched, name);
    }

    boolean known() {
        return !wynntils.get().isEmpty() || !fetched.isEmpty();
    }

    /** Whether you are in a guild whose members are not known yet. */
    boolean awaited() {
        return !guild.get().isEmpty() && !known();
    }
}
