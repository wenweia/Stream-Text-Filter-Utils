package net.wenweia.wynn.stfu.domain.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

class GuildMembersTest {

    private final Set<String> wynntils = new HashSet<>();
    private final List<String> asked = new ArrayList<>();
    private CompletableFuture<List<String>> answer =
            CompletableFuture.completedFuture(List.of("Alice"));
    private long now;

    private final GuildMembers members =
            new GuildMembers(
                    () -> "Guild",
                    () -> wynntils,
                    name -> {
                        asked.add(name);
                        return answer;
                    },
                    () -> now);

    private void run(int seconds) {
        for (int i = 0; i < seconds; i++) {
            now += 1000;
            members.tick();
        }
    }

    @Test
    void asksWynncraftOnceIfWynntilsHasNoList() {
        run(5);
        assertEquals(List.of(), asked, "Wynntils gets its chance first");
        run(600);
        assertTrue(members.has("alice"));
        assertFalse(members.has("Bob"));
        assertEquals(List.of("Guild"), asked);

        // Wynntils adds whoever joins to its empty list.
        wynntils.add("Bob");
        assertTrue(members.has("Bob"));
        assertTrue(members.has("Alice"));
    }

    @Test
    void asksEverLessOftenAfterFailures() {
        CompletableFuture<List<String>> known = answer;
        answer = CompletableFuture.failedFuture(new IllegalStateException("no connection"));
        run(600);
        assertEquals(4, asked.size(), "after one minute, then two, then three");
        answer = known;
        run(300);
        assertTrue(members.has("Alice"));
        assertEquals(5, asked.size());
    }
}
