package net.wenweia.wynn.stfu.domain.access;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.config.TooltipText;
import net.wenweia.wynn.stfu.domain.identity.Accounts;
import net.wenweia.wynn.stfu.util.Question;

/**
 * Whether you are Wynncraft staff, and what the settings say about that. It asks Wynncraft for your
 * rank only once something needs it: the settings are open, or staff wrote to you although you chose
 * not to let them past.
 */
public final class OwnRank {

    /**
     * The ranks that never see staff chat. Any other counts as staff, so that a rank STFU does not
     * know never locks out someone who needs the row.
     */
    private static final Set<String> NOT_STAFF = Set.of("Player", Accounts.MEDIA);

    /** What Wynncraft calls its staff, whichever tag they show in chat. */
    private static final Set<String> STAFF = Set.of("Moderator", "Administrator");

    private final Supplier<String> account;
    private final Question<String> yourRank;

    /** {@code account} is the id of the account in use, and {@code rankOf} takes an id. */
    public OwnRank(
            Supplier<String> account,
            Function<String, CompletableFuture<String>> rankOf,
            LongSupplier clock) {
        this.account = account;
        this.yourRank = new Question<>(rankOf, clock);
        RowNotes.registerLock(Toggle.WYNN_STAFF_CHAT, this::staffChatLock);
        RowNotes.registerFootnote(Toggle.ALLOW_STAFF, this::exemption);
    }

    /** Whether you are staff, as far as Wynncraft has said. */
    public boolean isStaff() {
        String rank = yourRank.about(account.get());
        return rank != null && STAFF.contains(rank);
    }

    private String exemption() {
        if (isStaff()) return null;
        return TooltipText.limited(
                "Staff are exempt from ignores, and client-side blocking tools are presumed to need"
                        + " to follow similar behaviour. This feature therefore excludes DMs from"
                        + " staff.");
    }

    private String staffChatLock() {
        String rank = yourRank.about(account.get());
        if (rank == null || !NOT_STAFF.contains(rank)) return null;
        return TooltipText.disabled("This feature is only useful for Wynncraft staff accounts.");
    }
}
