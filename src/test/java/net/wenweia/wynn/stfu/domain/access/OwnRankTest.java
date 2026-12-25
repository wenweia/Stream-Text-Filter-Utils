package net.wenweia.wynn.stfu.domain.access;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.CompletableFuture;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.Toggle;
import org.junit.jupiter.api.Test;

class OwnRankTest {

    private static void assertRank(String rank, boolean isStaff, boolean isLocked) {
        OwnRank you =
                new OwnRank(() -> "id", id -> CompletableFuture.completedFuture(rank), () -> 0);
        assertEquals(isStaff, you.isStaff(), rank);
        assertEquals(isLocked, RowNotes.lockOf(Toggle.WYNN_STAFF_CHAT) != null, rank);
    }

    @Test
    void whoIsStaffAndWhoIsLockedOutOfTheirChat() {
        assertRank("Player", false, true);
        assertRank("Media", false, true);
        assertRank("Moderator", true, false);
        assertRank("Administrator", true, false);
        // Nobody is locked out by mistake.
        assertRank("A rank from next year", false, false);
        assertRank(null, false, false);
    }
}
