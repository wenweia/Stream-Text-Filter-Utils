package net.wenweia.wynn.stfu.integrations.hooks;

import com.wynntils.models.guild.type.GuildRank;
import com.wynntils.utils.StringUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.config.TooltipText;

/** Every {@link ModHook}. To support another guild mod, write one and add it here. */
public final class ModHooks {

    /** The mod of one guild. {@code hook} takes what {@link ModHooks} calls maybeGuildMember. */
    private record GuildMod(String id, String guild, Function<Predicate<String>, ModHook> hook) {}

    private static final List<GuildMod> GUILD_MODS =
            List.of(new GuildMod("vetsmod", "Returners", VetsmodHook::new));

    /**
     * Other guild mods that show Discord messages in the game, by id. STFU promises nothing about
     * those, and the tooltip for guild chat says so. Each name has to sound like a mod's, because a
     * guild's alone reads as if Wynncraft had sent the messages.
     */
    private static final Map<String, String> UNSUPPORTED =
            Map.of(
                    "avoutils", "AvoUtils mod",
                    "cirrustracker", "CirrusTracker mod",
                    "edenmod", "EdenMod",
                    "guildapi", "Guild API mod",
                    "odyssey", "Odyssey mod",
                    "potsmod", "potsmod",
                    "seq", "Sequoia-mod",
                    "verge", "Verge mod",
                    "wynnbridge", "Imperial Client mod");

    /** Who gets a guild mod's staff chat. An owner is a chief too. */
    private static final Set<GuildRank> STAFF =
            Set.of(GuildRank.STRATEGIST, GuildRank.CHIEF, GuildRank.OWNER);

    private final List<ModHook> hooks = new ArrayList<>();

    /** The supported guild mod that is installed, or null. */
    private GuildMod supported;

    /** The names of the unsupported ones that are installed. */
    private final List<String> unsupported;

    /** The names of the installed mods whose join messages STFU can hide. */
    private final List<String> motds = new ArrayList<>();

    /**
     * {@code isInstalled} takes the id of a mod. {@code maybeGuildMember} takes a real name, and is
     * also true while your guild's members are not known.
     */
    public ModHooks(Predicate<String> isInstalled, Predicate<String> maybeGuildMember) {
        for (GuildMod mod : GUILD_MODS) {
            if (!isInstalled.test(mod.id())) continue;
            hooks.add(mod.hook().apply(maybeGuildMember));
            supported = mod;
        }
        unsupported =
                UNSUPPORTED.keySet().stream()
                        .filter(isInstalled)
                        .map(UNSUPPORTED::get)
                        .sorted()
                        .toList();
        hooks.add(new SimpleMotds());
        motds.add("Wynntils");
        if (supported != null) motds.add(supported.id());
        motds.addAll(SimpleMotds.installed(isInstalled));
    }

    /** The row that hides {@code line}, or null if it is no known mod's. */
    public Toggle classify(ChatLine line) {
        for (ModHook hook : hooks) {
            Toggle row = hook.classify(line);
            if (row != null) return row;
        }
        return null;
    }

    /**
     * Tells the tooltips which of the mods that STFU knows there are. It also locks the row for a
     * guild mod's staff chat while there is no such mod, or you are not staff. {@code yourGuild} is the name of your guild, and {@code yourRank} your rank in it. They are
     * empty and null while not known, when nothing can be said about them.
     */
    public void describe(Supplier<String> yourGuild, Supplier<GuildRank> yourRank) {
        RowNotes.registerText(RowNotes.GUILDS, () -> guilds(yourGuild.get()));
        RowNotes.registerText(RowNotes.DISCORD, this::discord);
        RowNotes.registerText(RowNotes.MOTDS, () -> String.join(", ", motds));
        RowNotes.registerLock(Toggle.GUILD_STAFF_CHAT, () -> lock(yourGuild.get(), yourRank.get()));
    }

    private String guilds(String yourGuild) {
        String name = supported == null ? yourGuild : supported.guild();
        return StringUtils.toPossessive(name.isEmpty() ? "your guild" : name);
    }

    private String discord() {
        String start = "discord messages received via ";
        List<String> lines = new ArrayList<>();
        if (supported != null) lines.add("Also includes " + start + supported.id() + ".");
        if (!unsupported.isEmpty()) {
            String names = String.join(" & ", unsupported);
            lines.add("Excludes " + start + names + " (not yet supported).");
        }
        if (lines.isEmpty()) {
            lines.add("Also includes " + start + "supported guildmods (none found).");
        }
        return String.join("\n", lines);
    }

    private String lock(String yourGuild, GuildRank yourRank) {
        if (yourGuild.isEmpty()) return null;
        if (supported != null) {
            boolean maybeStaff =
                    supported.guild().equals(yourGuild)
                            && (yourRank == null || STAFF.contains(yourRank));
            return maybeStaff
                    ? null
                    : TooltipText.disabled(
                            "You are not a chief or strategist of " + supported.guild() + ".");
        }
        for (GuildMod mod : GUILD_MODS) {
            if (mod.guild().equals(yourGuild)) return RowNotes.modsMissing(List.of(mod.id()), true);
        }
        return TooltipText.disabled(RowNotes.GUILDS + " mod is not yet supported by stfu.");
    }
}
