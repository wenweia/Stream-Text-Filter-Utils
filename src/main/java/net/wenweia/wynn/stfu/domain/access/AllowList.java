package net.wenweia.wynn.stfu.domain.access;

import com.wynntils.handlers.chat.type.RecipientType;
import java.util.function.BooleanSupplier;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.domain.identity.Names;

/** The "allow past its filters" rows, and the list of names below them. */
public final class AllowList {

    private final Rosters rosters;
    private final SavedRanks ranks;
    private final BooleanSupplier youAreStaff;

    public AllowList(Rosters rosters, SavedRanks ranks, BooleanSupplier youAreStaff) {
        this.rosters = rosters;
        this.ranks = ranks;
        this.youAreStaff = youAreStaff;
    }

    /**
     * Whether staff say {@code line}, and it gets past even {@link Toggle#DISABLE_ALL}. Wynncraft
     * exempts them from /ignore, so their direct messages always do, unless you are staff too.
     */
    public boolean exempts(ChatLine line) {
        // Wynncraft says those, such as that someone logged in.
        if (line.type() == RecipientType.INFO) return false;
        String name = line.senderName();
        if (name == null || !ranks.has(name, Toggle.ALLOW_STAFF)) return false;
        return Toggle.ALLOW_STAFF.isActive()
                || line.type() == RecipientType.PRIVATE && !youAreStaff.getAsBoolean();
    }

    /** Whether to show {@code name}, a real name. Null, for a name that cannot be read, is not. */
    public boolean allows(String name) {
        if (name == null) return false;
        return Names.isMe(name)
                || Toggle.ALLOW_GUILD.isActive() && rosters.inGuild(name)
                || Toggle.ALLOW_PARTY.isActive() && rosters.inParty(name)
                || Toggle.ALLOW_FRIENDS.isActive() && rosters.isFriend(name)
                || StfuConfig.current().isOnCustomList(name)
                || hasAllowedRank(name, Toggle.ALLOW_STAFF)
                || hasAllowedRank(name, Toggle.ALLOW_CT)
                || hasAllowedRank(name, Toggle.ALLOW_MEDIA);
    }

    private boolean hasAllowedRank(String name, Toggle rank) {
        return rank.isActive() && ranks.has(name, rank);
    }
}
