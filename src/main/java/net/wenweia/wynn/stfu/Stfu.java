package net.wenweia.wynn.stfu;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Models;
import com.wynntils.utils.mc.McUtils;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.wenweia.wynn.stfu.chat.ChatFilter;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.chat.LateGate;
import net.wenweia.wynn.stfu.chat.SentCommands;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.domain.access.AllowList;
import net.wenweia.wynn.stfu.domain.access.OwnRank;
import net.wenweia.wynn.stfu.domain.access.Rosters;
import net.wenweia.wynn.stfu.domain.access.SavedRanks;
import net.wenweia.wynn.stfu.domain.identity.Accounts;
import net.wenweia.wynn.stfu.gameplay.CoordinateHider;
import net.wenweia.wynn.stfu.gameplay.PlayerHider;
import net.wenweia.wynn.stfu.integrations.hooks.ModHooks;
import net.wenweia.wynn.stfu.integrations.settings.BorrowedSettings;
import net.wenweia.wynn.stfu.integrations.settings.Disguise;
import net.wenweia.wynn.stfu.integrations.settings.GhostLimit;
import net.wenweia.wynn.stfu.integrations.settings.InstalledMods;
import net.wenweia.wynn.stfu.integrations.settings.OtherMods;
import net.wenweia.wynn.stfu.integrations.settings.PersistStream;
import net.wenweia.wynn.stfu.integrations.settings.ServerToggle;
import net.wenweia.wynn.stfu.integrations.settings.StreamHiderKey;
import net.wenweia.wynn.stfu.ui.StfuCommand;
import net.wenweia.wynn.stfu.util.LogOnce;
import net.wenweia.wynn.stfu.util.SavedState;

/** Creates everything and connects it to the game and to Wynntils. */
public final class Stfu implements ClientModInitializer {

    public static final String MOD_ID = "wynn-stfu";

    @Override
    public void onInitializeClient() {
        StfuConfig.load(file(".json"));
        SavedState state = SavedState.load(file("-state.json"));
        StreamHiderKey.rememberIfNew(state);
        StfuCommand.register();
        // STFU's entrypoint runs before Wynntils' own, which creates the event bus.
        ClientLifecycleEvents.CLIENT_STARTED.register(
                client -> LogOnce.guard("Starting STFU", () -> connect(state)));
    }

    private static Path file(String ending) {
        return FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ending);
    }

    private static void connect(SavedState state) {
        BooleanSupplier onWorld = () -> Models.WorldState.onWorld();
        LongSupplier clock = System::currentTimeMillis;
        SavedRanks ranks = new SavedRanks(state, clock);
        SentCommands commands = new SentCommands(Handlers.Chat::queueChatCommand, clock);
        List<ServerToggle> serverToggles =
                ServerToggle.all(commands, state, Stfu::account, onWorld, clock);
        GhostLimit ghosts = new GhostLimit(commands, state, Stfu::account, onWorld, clock);
        PersistStream stream =
                new PersistStream(
                        Handlers.Chat::queueChatCommand,
                        () -> Models.StreamerMode.isInStream(),
                        () ->
                                onWorld.getAsBoolean()
                                        ? Models.WorldState.getServerJoinTimestamp()
                                        : PersistStream.NOT_ON_WORLD,
                        state,
                        Stfu::account,
                        clock);
        List<Consumer<ChatLine>> observers = new ArrayList<>();
        observers.add(line -> ranks.learn(line.sender()));
        serverToggles.forEach(toggle -> observers.add(toggle::observe));
        observers.add(ghosts::observe);
        observers.add(stream::observe);
        OtherMods mods = new InstalledMods();
        StreamHiderKey.takeOff(mods, state);
        Disguise disguise =
                new Disguise(
                        mods,
                        FabricLoader.getInstance()::isModLoaded,
                        Stfu::account,
                        state,
                        ranks,
                        Accounts::lookOf,
                        Accounts::rankOf,
                        clock);
        BorrowedSettings borrowed = new BorrowedSettings(mods, state, disguise::loans);
        Rosters rosters = new Rosters(clock);
        OwnRank ownRank = new OwnRank(Stfu::account, Accounts::rankOf, clock);
        AllowList allowList = new AllowList(rosters, ranks, ownRank::isStaff);
        ModHooks hooks =
                new ModHooks(FabricLoader.getInstance()::isModLoaded, rosters::maybeInGuild);
        hooks.describe(Rosters::guildName, () -> Models.Guild.getGuildRank());
        PlayerHider playerHider = new PlayerHider(allowList::allows);

        WynntilsMod.registerEventListener(rosters);
        WynntilsMod.registerEventListener(borrowed);
        WynntilsMod.registerEventListener(new CoordinateHider());
        WynntilsMod.registerEventListener(
                new ChatFilter(
                        commands,
                        observers,
                        hooks::classify,
                        allowList::allows,
                        allowList::exempts,
                        // The place for AutoReply, which waits in src/stash.
                        message -> {},
                        line -> McUtils.getChat().addClientSystemMessage(line.component())));
        WynntilsMod.registerEventListener(new LateGate(hooks::classify, allowList::exempts));

        onTick("Finding your guild's members", rosters::tick);
        onTick("Hiding players", playerHider::tick);
        onTick("Borrowing settings", borrowed::tick);
        onTick("Waiting for answers", commands::tick);
        serverToggles.forEach(toggle -> onTick("Sending a /toggle command", toggle::tick));
        onTick("Sending /toggle ghosts", ghosts::tick);
        onTick("Sending /stream", stream::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(
                client -> LogOnce.guard("Giving settings back", borrowed::giveAllBack));
    }

    /** The id of the account in use. */
    private static String account() {
        return McUtils.getUserProfileUUID().toString();
    }

    private static void onTick(String what, Runnable step) {
        ClientTickEvents.END_CLIENT_TICK.register(client -> LogOnce.guard(what, step));
    }
}
