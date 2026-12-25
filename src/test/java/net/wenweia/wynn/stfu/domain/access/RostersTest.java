package net.wenweia.wynn.stfu.domain.access;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RostersTest {

    @Test
    void yourFriendsStayFriendsWhileYouChangeWorlds() {
        Set<String> live = new HashSet<>(Set.of("Alice", "Bob"));
        Rosters.Roster friends = new Rosters.Roster(() -> live);
        friends.onFilled();

        // Two changes of state for one change of world: to the queue, then to the character menu.
        friends.onLeavingWorld();
        live.clear();
        friends.onLeavingWorld();
        assertTrue(friends.has("alice"));

        live.add("Alice");
        friends.onFilled();
        assertTrue(friends.has("Alice"));
        assertFalse(friends.has("Bob"), "no longer a friend");
    }
}
