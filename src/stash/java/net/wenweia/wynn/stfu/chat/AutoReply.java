package net.wenweia.wynn.stfu.chat;

import com.google.common.base.Ticker;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.wynntils.core.components.Models;
import com.wynntils.handlers.chat.type.RecipientType;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.domain.access.Rosters;
import net.wenweia.wynn.stfu.domain.access.SavedRanks;
import net.wenweia.wynn.stfu.domain.identity.Names;

/**
 * Answers direct messages that were hidden, once per sender every few minutes.
 *
 * <p>Not in the mod: Wynncraft counts this as a macro, and has not decided whether people with the
 * Media rank may use one. It works only for people with that rank. Until then, the test build
 * compiles it, so that it keeps up with the rest.
 *
 * <p>To put it in, move it to src/main, give {@code AutoReply.start(commands, rosters, ranks)} to the
 * {@code ChatFilter} in {@code Stfu}, and delete the sourceSets block in build.gradle. Add a test
 * that it answers each sender only once in a while, or two people with STFU could answer each other
 * for ever.
 */
public final class AutoReply {

    static final String MEDIA_ONLY =
            "Only for people with Wynncraft's Media rank. STFU knows yours by the colour of your"
                    + " name, for a week after you say something in local chat with your Media tag"
                    + " on.";

    /** Not for as long as other people's ranks, so that it ends soon after you lose yours. */
    private static final long RANK_LASTS = TimeUnit.DAYS.toMillis(7);

    private static final Duration COOLDOWN = Duration.ofMinutes(4);

    /** Enough of the text to know its echo by. */
    private static final int ECHO_LENGTH = 30;

    /** The first line of the server's answer to a message to someone who is offline. */
    private static final Pattern OFFLINE_REPLY =
            Pattern.compile(" (?<name>\\S+) is not online on the Wynncraft network\\.");

    /** The second line of that answer. */
    private static final Pattern OFFLINE_HINT = Pattern.compile("Be sure to use exact names, ");

    private final SentCommands commands;
    private final BooleanSupplier canAnswer;
    private final BooleanSupplier isMedia;
    private final Cache<String, Boolean> answered;

    /**
     * Answers nobody while {@code canAnswer} is false, such as before your lists have loaded, when a
     * friend still looks like a stranger.
     */
    AutoReply(
            SentCommands commands,
            BooleanSupplier canAnswer,
            BooleanSupplier isMedia,
            Ticker clock) {
        this.commands = commands;
        this.canAnswer = canAnswer;
        this.isMedia = isMedia;
        this.answered = CacheBuilder.newBuilder().expireAfterWrite(COOLDOWN).ticker(clock).build();
        RowNotes.registerReply(() -> isMedia.getAsBoolean() ? null : MEDIA_ONLY);
    }

    /** What to give {@link ChatFilter} for the direct messages it hides. */
    public static Consumer<ChatLine> start(
            SentCommands commands, Rosters rosters, SavedRanks ranks) {
        return new AutoReply(
                        commands,
                        // Off world, the answer would wait, and its echo would come too late.
                        () -> rosters.settled() && Models.WorldState.onWorld(),
                        () -> ranks.has(Names.me(), Toggle.ALLOW_MEDIA, RANK_LASTS),
                        Ticker.systemTicker())
                ::onHidden;
    }

    /** {@code line} is a direct message to you that STFU has just hidden. */
    void onHidden(ChatLine line) {
        if (!isMedia.getAsBoolean()) return;
        String name = line.senderName();
        String text = StfuConfig.current().reply().replaceAll("[\\s§]+", " ").strip();
        if (name == null || Names.isMe(name) || text.isEmpty()) return;
        if (LinePatterns.STAFF_DIRECT_MESSAGE.matcher(line.text(ChatLine.Form.PLAIN)).find())
            return;
        if (!canAnswer.getAsBoolean()) return;

        // Also stops two people with STFU from answering each other for ever.
        String key = name.toLowerCase(Locale.ROOT);
        if (answered.getIfPresent(key) != null) return;
        answered.put(key, true);

        String cut = text.substring(0, Math.min(text.length(), StfuConfig.MAX_REPLY));
        commands.send(
                "msg " + name + " " + cut,
                answer -> isEcho(answer, cut) || isOfflineReply(answer, name),
                2,
                answer -> {},
                () -> {});
    }

    private static boolean isEcho(ChatLine line, String text) {
        if (!line.isOutgoing()) return false;
        String start = squash(text);
        start = start.substring(0, Math.min(start.length(), ECHO_LENGTH));
        return squash(line.text(ChatLine.Form.PLAIN)).contains(start);
    }

    private static String squash(String text) {
        return text.replaceAll("\\s+", "");
    }

    private static boolean isOfflineReply(ChatLine line, String name) {
        if (line.type() != RecipientType.INFO) return false;
        String plain = line.text(ChatLine.Form.PLAIN);
        Matcher offline = OFFLINE_REPLY.matcher(plain);
        return offline.find() && offline.group("name").equalsIgnoreCase(name)
                || OFFLINE_HINT.matcher(plain).find();
    }
}
