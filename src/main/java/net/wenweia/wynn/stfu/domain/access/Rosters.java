package net.wenweia.wynn.stfu.domain.access;

import com.wynntils.core.components.Models;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.models.players.event.FriendsEvent;
import com.wynntils.models.players.event.PartyEvent;
import com.wynntils.models.worlds.event.WorldStateEvent;
import com.wynntils.models.worlds.type.WorldState;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.domain.identity.Accounts;
import net.wenweia.wynn.stfu.domain.identity.Names;

/**
 * Who is in your guild and your party, and who your friends are. Wynntils empties the last two lists
 * on every world change and fills them again about a second later, so until then these answer from a
 * copy.
 */
public final class Rosters {

    /** After this long on a world, a list that is still empty is one that never fills. */
    private static final long FILLED_BY = TimeUnit.MINUTES.toMillis(1);

    /** One list. */
    static final class Roster {

        private final Supplier<? extends Collection<String>> live;
        private List<String> copy = List.of();
        private boolean filled;
        private boolean everFilled;

        Roster(Supplier<? extends Collection<String>> live) {
            this.live = live;
        }

        boolean has(String name) {
            return Names.contains(live.get(), name) || !filled && Names.contains(copy, name);
        }

        void onLeavingWorld() {
            if (filled) copy = List.copyOf(live.get());
            filled = false;
        }

        void onFilled() {
            filled = true;
            everFilled = true;
        }
    }

    private final Roster party = new Roster(() -> Models.Party.getPartyMembers());
    private final Roster friends = new Roster(() -> Models.Friends.getFriends());
    private final GuildMembers guild;
    private final LongSupplier clock;
    private long firstWorldAt = -1;

    public Rosters(LongSupplier clock) {
        this.clock = clock;
        this.guild =
                new GuildMembers(
                        Rosters::guildName,
                        () -> Models.Guild.getGuildMembers(),
                        Accounts::membersOf,
                        clock);
        RowNotes.register(Toggle.ALLOW_PARTY, () -> noteIfOff(Models.Party.queryPartyMembers));
        RowNotes.register(Toggle.ALLOW_FRIENDS, () -> noteIfOff(Models.Friends.queryFriendsList));
    }

    private static String noteIfOff(Config<Boolean> setting) {
        return setting.get() ? null : RowNotes.settingOff(setting.getDisplayName());
    }

    /** The name of your guild. Empty if you have none, and until Wynntils has read it. */
    public static String guildName() {
        return Models.Guild.getGuildName();
    }

    boolean inGuild(String name) {
        return guild.has(name);
    }

    boolean inParty(String name) {
        return party.has(name);
    }

    boolean isFriend(String name) {
        return friends.has(name);
    }

    /** As {@link #inGuild}, but also true while your guild's members are not known. */
    public boolean maybeInGuild(String name) {
        return !guild.known() || guild.has(name);
    }

    /** Call it every tick. */
    public void tick() {
        if (Models.WorldState.onWorld()) guild.tick();
    }

    /**
     * Whether every list has filled this session, or has had long enough to. Only {@code AutoReply}
     * in src/stash asks.
     */
    public boolean settled() {
        if (firstWorldAt < 0 || guild.awaited()) return false;
        return guild.known() && party.everFilled && friends.everFilled
                || clock.getAsLong() - firstWorldAt > FILLED_BY;
    }

    /** First, so that the lists are copied before Wynntils empties them. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onWorldState(WorldStateEvent event) {
        if (event.getNewState() == WorldState.WORLD) {
            if (firstWorldAt < 0) firstWorldAt = clock.getAsLong();
        } else {
            party.onLeavingWorld();
            friends.onLeavingWorld();
        }
    }

    /** Wynntils also sends this when it empties the list, which it does off world. */
    @SubscribeEvent
    public void onParty(PartyEvent.Listed event) {
        if (Models.WorldState.onWorld()) party.onFilled();
    }

    @SubscribeEvent
    public void onFriends(FriendsEvent.Listed event) {
        if (Models.WorldState.onWorld()) friends.onFilled();
    }
}
