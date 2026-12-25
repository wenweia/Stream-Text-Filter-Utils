package net.wenweia.wynn.stfu.chat;

import static net.wenweia.wynn.stfu.chat.ChatLine.Form.PLAIN;
import static net.wenweia.wynn.stfu.chat.ChatLine.Form.RAW;
import static net.wenweia.wynn.stfu.chat.ChatLine.Form.UNWRAPPED;

import com.wynntils.handlers.chat.type.RecipientType;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.wenweia.wynn.stfu.config.Toggle;

/**
 * Every piece of Wynncraft's wording that STFU knows. When Wynncraft changes a message, fix its line
 * here; {@code LogReplayTest} shows which one stopped matching.
 */
public final class LinePatterns {

    /**
     * Lines that {@code pattern} is found in belong to {@code row}. A null {@code type} means any.
     */
    record Rule(Toggle row, RecipientType type, ChatLine.Form form, Pattern pattern) {

        boolean matches(ChatLine line) {
            return (type == null || type == line.type()) && pattern.matcher(line.text(form)).find();
        }
    }

    private static final String COLOUR = "§(?<colour>#[0-9a-f]{8}|[0-9a-f])";
    private static final String NAME = "(?<nick>§o)?(?<name>[^§:\\uE060]+?)";

    /** A sender's name in front of what they say or do, for patterns that need no more of it. */
    private static final String ANY_NAME = "(?:§o[^§]+§r§e|\\w{1,16})";

    /** The tags of the ranks whose logins Wynncraft announces. */
    private static final String LOGIN_TAGS = "\\uE014-\\uE025\\uE08A";

    /** In a direct message, everything from this arrow on is about the receiver. */
    static final String ARROW = "\uE003";

    /** Every line of a thrown bomb is in this colour. So are crates and other store messages. */
    static final String STORE_COLOUR = "§#a0c84bff";

    /** The first line of a thrown bomb. The other six are up to {@link LineClassifier}. */
    static final Rule BOMB_THROWN =
            rule(
                    Toggle.BOMBS_HERE,
                    RecipientType.INFO,
                    UNWRAPPED,
                    "^" + STORE_COLOUR + badge("14") + " *§l[A-Z][A-Za-z ]+ Bomb$");

    static final Rule BOMB_EXPIRED =
            rule(
                    Toggle.BOMBS_HERE,
                    RecipientType.INFO,
                    UNWRAPPED,
                    "^" + STORE_COLOUR + badge("14") + "§#ffd750ff.+? Bomb has expired!");

    /** What you get for a world event comes on the same channel as the notices, under a pill. */
    private static final String EVENT_REWARD =
            " *(?:§(?:#[0-9a-f]{8}|[0-9a-f]))?"
                    + "(?:\\uE060|Event Completed|\\+\\d|Claim your rewards)";

    static final Rule SYSTEM_TIP =
            rule(Toggle.SYSTEM_TIPS, RecipientType.INFO, UNWRAPPED, "^§#a0aec0ff" + badge("1B"));

    /** Words that hardly come without something for sale. Selling to other players is not meant. */
    private static final String SALE =
            "\\b(?:purchas(?:e|es|ing)|(?<!sell/)buy(?:ing)?|(?<!for )sales?|discounts?|bundles?"
                    + "|bombs)\\b|\\d% off\\b";

    /**
     * Something for sale on Wynncraft's store, in the text of a tip and the addresses it links to.
     * Loose on purpose, so that adverts that Wynncraft has yet to write match too: any link to a
     * store, any mention of Wynncraft's own, or a word from {@link #SALE}.
     */
    static final Pattern STORE_ADVERT =
            Pattern.compile(
                    "\\bwynn\\w*\\.\\w+/\\S*(?:store|shop|sale)|\\b(?:store|shop)\\.wynn|\\btebex\\.io"
                            + "|\\b(?:our|the|wynncraft|web|online)\\W*(?:store|shop)\\b|"
                            + SALE,
                    Pattern.CASE_INSENSITIVE);

    /** Something that is only free there, as in "Grab 3 free Blizzard Crates on our store". */
    static final Pattern STORE_GIVEAWAY =
            Pattern.compile(
                    "^(?!.*(?:" + SALE + ")).*\\b(?:claim|grab)\\b[^.!]*\\bfree\\b",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /** The first rule that matches decides, so the order matters where it says so. */
    static final List<Rule> RULES =
            List.of(
                    rule(
                            Toggle.WYNN_STAFF_CHAT,
                            null,
                            PLAIN,
                            "^(?:[\\uE000-\\uE0FF]\\uE002 |\\uE001 )?\\[Staff-Chat\\] "),

                    // Posted as guild chat by the attackers' own mods, so before GUILD_CHAT.
                    rule(
                            Toggle.GUILD_WARS,
                            RecipientType.GUILD,
                            PLAIN,
                            " defense is (?:Very Low|Low|Medium|High|Very High)\\s*$"),

                    // What someone says has a rank pill after the badge. The guild's own messages
                    // do not, and are told apart below by their wording.
                    rule(
                            Toggle.GUILD_CHAT,
                            RecipientType.GUILD,
                            UNWRAPPED,
                            "^§b"
                                    + badge("06")
                                    + "(?:§(?:#[0-9a-f]{8}|r))*[\\uE060\\uE010\\uE06B]"),
                    guild(Toggle.GUILD_RAIDS, " finished .+ and claimed "),
                    guild(Toggle.OBJECTIVE_COMPLETIONS, "has finished their weekly objective"),
                    guild(
                            Toggle.OBJECTIVE_GOALS,
                            "weekly guild objectives|objective goal reached|guild objectives"
                                    + " finished"),
                    guild(Toggle.GUILD_BANK, "the guild bank \\("),
                    guild(Toggle.GUILD_REWARDS, " rewarded .+ to "),
                    guild(
                            Toggle.GUILD_ROSTER,
                            "has joined the guild|has left the guild|has kicked|has invited"
                                    + "|has uninvited|guild rank from"),
                    guild(Toggle.ALLIANCES, "alliance|to be allied| per hour to "),
                    guild(
                            Toggle.GUILD_MILESTONES,
                            "guild season|guild level up|boosting the guild"),
                    // Last of the guild's, because its words are the most common ones.
                    guild(
                            Toggle.TERRITORIES,
                            "territory | bonuses on | bonus from | upgrades on | to level |loadout"
                                    + "|headquarters|changed the global"),
                    rule(
                            Toggle.GUILD_REWARDS,
                            RecipientType.INFO,
                            UNWRAPPED,
                            "^§bYou have unclaimed guild rewards\\."),

                    // What someone says has a name and a colon. The rest of the type is notices.
                    rule(
                            Toggle.PARTY_CHAT,
                            RecipientType.PARTY,
                            UNWRAPPED,
                            "^§e" + badge("05") + ANY_NAME + ": §f"),
                    rule(Toggle.PARTY_NOTICES, RecipientType.PARTY, PLAIN, ""),
                    rule(
                            Toggle.PARTY_NOTICES,
                            RecipientType.INFO,
                            PLAIN,
                            "^\\s*You have been invited to join .+ party!"),
                    rule(Toggle.DIRECT_MESSAGES, RecipientType.PRIVATE, PLAIN, ""),
                    rule(Toggle.SHOUTS, RecipientType.SHOUT, PLAIN, ""),
                    rule(Toggle.LOCAL_CHAT, RecipientType.LOCAL, PLAIN, ""),
                    // Chat from other worlds is what their players' ghosts say on yours.
                    rule(Toggle.GHOST_CHAT, RecipientType.GLOBAL, PLAIN, ""),
                    BOMB_THROWN,
                    BOMB_EXPIRED,
                    rule(
                            Toggle.WORLD_EVENTS,
                            RecipientType.INFO,
                            UNWRAPPED,
                            "^§#00bdbfff" + badge("0D") + "(?!" + EVENT_REWARD + ")"),
                    rule(
                            Toggle.HOUSING_VISITORS,
                            RecipientType.INFO,
                            UNWRAPPED,
                            "^§e"
                                    + ANY_NAME
                                    + " (?:is visiting this island\\. Say hi!"
                                    + "|left this island\\.|has upvoted this house!)$"),
                    rule(
                            Toggle.LOGIN_ANNOUNCEMENTS,
                            RecipientType.INFO,
                            PLAIN,
                            "^[" + LOGIN_TAGS + "] .+ has just logged in!"),
                    SYSTEM_TIP,
                    rule(
                            Toggle.WYNN_MOTDS,
                            RecipientType.INFO,
                            RAW,
                            "^\\s*§6§lWelcome to Wynncraft!"));

    /** Ghosts speak like people on your own world. */
    private static final Pattern LOCAL_SENDER =
            Pattern.compile("\\uE013\\u2064{2,3}" + COLOUR + NAME + "[§:]");

    /** The name, whether it is a nickname, and its colour, in each kind of line from a player. */
    static final Map<RecipientType, Pattern> SENDERS =
            Map.of(
                    RecipientType.PRIVATE,
                    Pattern.compile(
                            "^§#ddcc99ff"
                                    + badge("07")
                                    // The world of a sender who is on another one.
                                    + "(?:§8\\uE060[\\uE030-\\uE059]+\\uE062§f[\\uE000-\\uE029]+"
                                    + "§#ddcc99ff )?"
                                    + COLOUR
                                    + NAME
                                    + "(?:§r)?§#ddcc99ff(?:§o)? \\uE003 "),
                    RecipientType.SHOUT,
                    Pattern.compile(
                            "^" + COLOUR + badge("15") + NAME + "(?:§r§#bd45ffff)? \\uE060"),
                    RecipientType.LOCAL,
                    LOCAL_SENDER,
                    RecipientType.GLOBAL,
                    LOCAL_SENDER,
                    // Only the login announcement of a player with a rank.
                    RecipientType.INFO,
                    Pattern.compile(
                            "^§f["
                                    + LOGIN_TAGS
                                    + "] "
                                    + COLOUR
                                    + NAME
                                    + "(?:§r)?(?:§f)? ?§.has just logged in!"));

    /** The rank that a name's colour stands for. Wynncraft's other colours are for paid ranks. */
    public static final Map<String, Toggle> RANK_COLOURS =
            Map.of(
                    "3", Toggle.ALLOW_CT,
                    "6", Toggle.ALLOW_STAFF,
                    "4", Toggle.ALLOW_STAFF,
                    "#d11111ff", Toggle.ALLOW_STAFF,
                    "#e85abaff", Toggle.ALLOW_MEDIA);

    /** A direct message that a guild mod sent as staff chat. */
    public static final Pattern STAFF_DIRECT_MESSAGE =
            Pattern.compile("^[^:]* \\uE003 [^:]*:\\s*🔐");

    /**
     * The server's answer to a {@code /toggle} that flips something, which says whether that is hidden
     * now.
     */
    public static final Pattern TOGGLE_REPLY =
            Pattern.compile(
                    "^§a"
                            + badge("08")
                            + "You (?:can|will) (?:(?<hidden>(?:now )?no longer)|now) (?<what>.+)");

    /** The server's answer to {@code /toggle ghosts} with a value. */
    public static final Pattern GHOSTS_REPLY =
            Pattern.compile("^§a" + badge("08") + "Your ghost limit was set to (?<limit>\\w+)");

    /** The server's answer to {@code /stream}, which says whether it is on now. */
    public static final Pattern STREAM_REPLY =
            Pattern.compile(
                    "^§a" + badge("08") + "Streamer mode (?:was )?(?:(?<on>enabled)|disabled)");

    private LinePatterns() {}

    /**
     * The glyphs at the start of a channel's line. The number names the channel in the full badge.
     * The short one, for a line that follows another of its channel, is the same for all of them.
     */
    public static String badge(String number) {
        return "(?:\\uE0" + number + "\\uE002|\\uE001) ";
    }

    private static Rule rule(
            Toggle row, RecipientType type, ChatLine.Form form, String expression) {
        return new Rule(row, type, form, Pattern.compile(expression));
    }

    /** A message from the guild itself, by its wording alone. */
    private static Rule guild(Toggle row, String words) {
        return new Rule(
                row,
                RecipientType.GUILD,
                PLAIN,
                Pattern.compile(words, Pattern.CASE_INSENSITIVE | Pattern.DOTALL));
    }
}
