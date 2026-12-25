package net.wenweia.wynn.stfu.config;

import java.util.Locale;

/**
 * Every row of the settings screen, in order. The screen, the config file and the defaults all come
 * from this list, so a new row is one entry here.
 *
 * <p>On means hidden, except for {@link #DISABLE_STFU} and in {@link ToggleGroup#ALLOW} and {@link
 * ToggleGroup#DISGUISE}.</p>
 */
public enum Toggle {
    DISABLE_STFU(
            ToggleGroup.GLOBAL,
            "Disable STFU",
            true,
            "§lDisables all of STFU's filters",
            "(This is what the /stfu command toggles)"),
    DISABLE_ALL(
            ToggleGroup.GLOBAL,
            "Disable All Messages",
            false,
            "Blocks all filterable content.",
            "This includes guild mod messages, motds, wynn chat content, etc.",
            Footnotes.STORE_ADVERTS),

    ALLOW_GUILD(
            ToggleGroup.ALLOW, "Guild Members", true, "Allows guild members past enabled filters."),
    ALLOW_PARTY(
            ToggleGroup.ALLOW, "Party Members", true, "Allows party members past enabled filters."),
    ALLOW_FRIENDS(ToggleGroup.ALLOW, "Friends", true, "Allows friends past enabled filters."),
    ALLOW_STAFF(
            ToggleGroup.ALLOW,
            "Staff",
            true,
            "Allows staff past enabled filters.",
            "i.e. Wynn's gold/red staff ranks."),
    ALLOW_CT(
            ToggleGroup.ALLOW,
            "Content Team",
            true,
            "Allows CT past enabled filters.",
            "i.e. Wynn's teal CT ranks."),
    ALLOW_MEDIA(
            ToggleGroup.ALLOW,
            "Media",
            true,
            "Allows media past enabled filters.",
            "i.e. Wynn's pink media rank."),

    DIRECT_MESSAGES(
            ToggleGroup.CHAT, "Direct Messages", true, "Hides direct messages from other players."),
    WYNN_STAFF_CHAT(
            ToggleGroup.STAFF,
            "Wynncraft Staff Chat",
            true,
            "Hides chat intended for mods/admins.",
            "Limited to known internal message types."),
    GUILD_STAFF_CHAT(
            ToggleGroup.STAFF,
            "Guild Mod Staff Chat",
            true,
            "Hides chat intended for strats/chiefs.",
            "Depends on an integration with " + RowNotes.GUILDS + " mod."),
    PARTY_CHAT(
            ToggleGroup.PARTY,
            "Party Chat",
            false,
            "Hides what people say in party chat.",
            "i.e. Chat sent with /p <msg>"),
    PARTY_NOTICES(
            ToggleGroup.PARTY,
            "Party Notices",
            false,
            "Hides party-related notices.",
            "i.e. users joining/leaving your party, etc"),
    LOCAL_CHAT(
            ToggleGroup.LOCAL,
            "Local Chat §7(On-world)",
            true,
            "Hides what players say in local chat.",
            "i.e. White chat messages sent by others on your world without a channel command."),
    GHOST_CHAT(
            ToggleGroup.LOCAL,
            "Local Chat §7(Cross-world)",
            true,
            "Hides what ghosts say in local chat.",
            "i.e. White chat messages sent by users on other worlds without a channel command."),
    GUILD_CHAT(
            ToggleGroup.GUILD,
            "Guild Chat",
            false,
            "Hides what people say in guild chat.",
            "i.e. Chat sent with /g <msg>.\n" + RowNotes.DISCORD),
    GUILD_WARS(
            ToggleGroup.GUILD,
            "Guild War Messages",
            true,
            "Hides war messages.",
            "Uses /toggle war. While STFU is on, this also stops you being pulled into wars."),
    GUILD_RAIDS(
            ToggleGroup.GUILD,
            "Graid Messages",
            true,
            "Hides msgs resulting from others' graiding."),
    OBJECTIVE_COMPLETIONS(
            ToggleGroup.GUILD,
            "Objective Completions",
            true,
            "Hides others' objective completions."),
    OBJECTIVE_GOALS(
            ToggleGroup.GUILD,
            "Objective Goals",
            true,
            "Hides guild objective milestones.",
            "i.e. the messages sent when a certain number of people in the guild have fulfilled"
                    + " their weekly objectives"),
    GUILD_BANK(
            ToggleGroup.GUILD,
            "Bank",
            true,
            "Hides msgs resulting from gbanks.",
            "i.e. the messages sent to chat when someone deposits or withdraws some item from your"
                    + " guild's bank."),
    GUILD_REWARDS(
            ToggleGroup.GUILD,
            "Rewards",
            true,
            "Hides reminders to claim rewards.",
            "i.e. the messages sent when you have outstanding gtomes/etc to claim."),
    TERRITORIES(
            ToggleGroup.GUILD,
            "Territories",
            true,
            "Hides territory reconfigurations.",
            "i.e. hq, loadout, tax, etc. changes."),
    ALLIANCES(
            ToggleGroup.GUILD,
            "Alliances",
            true,
            "Hides alliance reconfigurations.",
            "i.e. Formations, disbandments, changes to tributes, etc."),
    GUILD_ROSTER(
            ToggleGroup.GUILD,
            "Roster",
            true,
            "Hides guild roster updates.",
            "These include invites, rank changes, joins, leaves, and kicks."),
    GUILD_MILESTONES(
            ToggleGroup.GUILD,
            "Milestones",
            true,
            "Hides guild achievement announcements.",
            "i.e. season placements, level ups, boosts, etc."),
    SHOUTS(ToggleGroup.STORE, "Shouts", true, "Hides shouts."),
    BOMBS_HERE(
            ToggleGroup.STORE,
            "Bombs",
            false,
            "Hides bombs thrown on your world.",
            "Bombs thrown by you will be announced regardless."),
    BOMB_BELLS(
            ToggleGroup.STORE,
            "Bombbell",
            true,
            "Turns bomb bells off.",
            "Uses /toggle bombbell. Wynntils' bomb list will then only list those on your own"
                    + " world."),
    PET_CHAT(ToggleGroup.STORE, "Pets", true, "Hides chat messages from pets."),
    LOGIN_ANNOUNCEMENTS(
            ToggleGroup.STORE, "Login Announcements", true, "Hides ranked players logging in."),
    WORLD_EVENTS(
            ToggleGroup.SYSTEM,
            "World Events",
            true,
            "Hides world event notices.",
            "Your rewards are still shown."),
    FRIEND_MOVEMENT(
            ToggleGroup.SYSTEM,
            "Friend Movement",
            true,
            "Turns friend popups off.",
            "Uses /toggle friendpopups. Disables notifications from friends' movements between"
                    + " worlds."),
    HOUSING_VISITORS(
            ToggleGroup.SYSTEM,
            "Housing Visitors",
            true,
            "Hides players' island interactions.",
            "i.e. joining, leaving, upvoting, etc."),
    LEVEL_UPS(ToggleGroup.SYSTEM, "Level-ups", true, "Hides other players' level-ups."),
    PARTY_FINDER(ToggleGroup.SYSTEM, "Party Finder", true, "Hides party finder adverts."),
    SYSTEM_TIPS(
            ToggleGroup.SYSTEM,
            "System Tips",
            true,
            "Hides Wynncraft's tips.",
            "i.e. reminders about commands, socials, festivals, etc.",
            Footnotes.STORE_ADVERTS),
    WYNN_MOTDS(ToggleGroup.SYSTEM, "Wynn MOTDs", true, "Hides Wynncraft's welcome message."),
    MOD_MOTDS(
            ToggleGroup.CHAT,
            "Mod MOTDs",
            true,
            "Hides on-join messages from supported mods.",
            "Of the mods you currently have installed, stfu currently supports motd-hiding for "
                    + RowNotes.MOTDS
                    + "."),

    HIDE_PLAYERS(
            ToggleGroup.GAMEPLAY,
            "Hide Other Players",
            false,
            "Physically hides players' characters.",
            "This makes other players physically invisible, unless you have allowed them past your"
                    + " filters."),
    HIDE_GHOSTS(
            ToggleGroup.GAMEPLAY,
            "Hide Player Ghosts",
            false,
            "Turns ghosts off.",
            "Uses /toggle ghosts none. Disables physical previews of players' characters when they"
                    + " are not in your world."),
    HIDE_PETS(ToggleGroup.GAMEPLAY, "Hide Pets", false, "Hides pets, including your own."),
    HIDE_COORDINATES(
            ToggleGroup.GAMEPLAY,
            "Hide Coordinates",
            false,
            "Hides coordinates.",
            "i.e. On your HUD, in chat, and in F3. This switches Stream Hider on."),

    DISGUISE(
            ToggleGroup.DISGUISE,
            "Disguise as Main",
            false,
            "Shows your main's skin, name, etc.",
            null,
            TooltipText.restricted(
                    "This feature is intended for Media players seeking to avoid the attention"
                            + " attracted by their main. It allows such users to record on an alt as"
                            + " if it were their main. Use for any other purpose likely conflicts"
                            + " with rule 10.")),
    PERSIST_STREAM(
            ToggleGroup.DISGUISE,
            "Persist /stream",
            true,
            "Keeps /stream active across worlds.",
            "If you enable /stream then switch worlds, Wynn switches it off. This prevents that,"
                    + " until you switch it off yourself.");

    private static final class Footnotes {

        /** For the rows that would hide them otherwise. The class {@code Promotions} finds them. */
        static final String STORE_ADVERTS =
                TooltipText.limited(
                        "By modding convention, mods do not hide promotions that Wynncraft earns"
                                + " revenue from. This feature therefore excludes adverts for its"
                                + " store.");
    }

    /** The row's name in the config file. */
    final String id;

    public final ToggleGroup group;
    public final String label;
    public final boolean onByDefault;
    public final String tooltip;

    Toggle(ToggleGroup group, String label, boolean onByDefault, String summary) {
        this(group, label, onByDefault, summary, null);
    }

    Toggle(ToggleGroup group, String label, boolean onByDefault, String summary, String details) {
        this(group, label, onByDefault, summary, details, null);
    }

    /** {@code details} and {@code footnote} may be null. */
    Toggle(
            ToggleGroup group,
            String label,
            boolean onByDefault,
            String summary,
            String details,
            String footnote) {
        this.id = name().toLowerCase(Locale.ROOT);
        this.group = group;
        this.label = label;
        this.onByDefault = onByDefault;
        this.tooltip = TooltipText.withFootnote(TooltipText.of(summary, details), footnote);
    }

    /** Whether the row is on and STFU is not disabled. */
    public boolean isActive() {
        StfuConfig config = StfuConfig.current();
        return config.isOn(this) && !config.isOn(DISABLE_STFU);
    }
}
