package net.wenweia.wynn.stfu.chat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.chat.type.RecipientType;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import net.wenweia.wynn.stfu.config.Toggle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Runs real chat logs through the patterns and prints how many lines each row would hide, and nothing
 * that anyone said. Run it after a Wynncraft update: a row that falls to zero is the one to fix.
 * {@code build.gradle} has the command.
 */
@EnabledIfSystemProperty(named = "stfu.logs", matches = ".+")
class LogReplayTest {

    /** Wynntils logs each line it gets, with & for § and with codes that patterns never see. */
    private static final Pattern LOGGED = Pattern.compile("\\[CHAT/([A-Z_]+)\\] (.*)");

    /** Every line in the log starts with the time, except the rest of a message with breaks. */
    private static final Pattern NEW_ENTRY = Pattern.compile("^\\[\\d");

    /** How much of a file tells it from the others. */
    private static final int START_LENGTH = 64 * 1024;

    private static final Pattern HIDDEN_CODES =
            Pattern.compile("&\\{sc:[^}]*\\}|&\\[\\d+\\]|&<\\d+>");

    /** What the server answers to the commands that STFU sends for a row. */
    private static final Map<String, Pattern> ANSWERS =
            Map.of(
                    "(answer to a /toggle that flips)",
                    LinePatterns.TOGGLE_REPLY,
                    "(answer to /toggle ghosts)",
                    LinePatterns.GHOSTS_REPLY,
                    "(answer to /stream)",
                    LinePatterns.STREAM_REPLY);

    private final Map<String, Integer> counts = new TreeMap<>();
    private final Set<Integer> startsSeen = new HashSet<>();
    private LineClassifier classifier;
    private int lines;

    @Test
    void replay() throws IOException {
        for (String folder : System.getProperty("stfu.logs").split(File.pathSeparator)) {
            try (Stream<Path> files = Files.walk(Path.of(folder))) {
                for (Path file : files.filter(LogReplayTest::isLog).sorted().toList()) read(file);
            }
        }
        System.out.println(lines + " lines");
        counts.forEach((name, count) -> System.out.println("%7d  %s".formatted(count, name)));
        assertTrue(lines > 0, "no chat lines in that folder");
    }

    private static boolean isLog(Path file) {
        return file.toString().endsWith(".log") || file.toString().endsWith(".log.gz");
    }

    private void read(Path file) throws IOException {
        classifier = new LineClassifier();
        RecipientType type = null;
        StringBuilder message = new StringBuilder();
        try (InputStream in = new BufferedInputStream(open(file), START_LENGTH)) {
            in.mark(START_LENGTH);
            // The game leaves copies of its latest log around.
            if (!startsSeen.add(Arrays.hashCode(in.readNBytes(START_LENGTH)))) return;
            in.reset();

            BufferedReader reader =
                    new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String text = reader.readLine(); text != null; text = reader.readLine()) {
                if (type != null && !NEW_ENTRY.matcher(text).find()) {
                    message.append('\n').append(text);
                    continue;
                }
                count(type, message);
                type = null;
                Matcher logged = LOGGED.matcher(text);
                if (!logged.find()) continue;
                type = typeNamed(logged.group(1));
                message = new StringBuilder(logged.group(2));
            }
        }
        count(type, message);
    }

    private static InputStream open(Path file) throws IOException {
        InputStream in = Files.newInputStream(file);
        return file.toString().endsWith(".gz") ? new GZIPInputStream(in) : in;
    }

    /** Null for the types that older versions of Wynntils had. */
    private static RecipientType typeNamed(String name) {
        for (RecipientType type : RecipientType.values()) {
            if (type.name().equals(name)) return type;
        }
        return null;
    }

    private void count(RecipientType type, StringBuilder message) {
        if (type == null) return;
        lines++;
        String coded = HIDDEN_CODES.matcher(message).replaceAll("").replace('&', '§');
        ChatLine line = new ChatLine(StyledText.fromString(coded), type);
        Toggle row = classifier.classify(line);
        boolean staff =
                LinePatterns.STAFF_DIRECT_MESSAGE.matcher(line.text(ChatLine.Form.PLAIN)).find();
        String name = row == null ? "(no row, " + type + ")" : row.name();
        if (staff) name += " (staff)";
        if (Promotions.contain(line)) name += " (store advert, so it stays)";
        counts.merge(name, 1, Integer::sum);
        ANSWERS.forEach(
                (command, answer) -> {
                    if (answer.matcher(line.text(ChatLine.Form.UNWRAPPED)).find()) {
                        counts.merge(command, 1, Integer::sum);
                    }
                });
        Pattern sender = LinePatterns.SENDERS.get(type);
        if (sender != null
                && type != RecipientType.INFO
                && !sender.matcher(line.text(ChatLine.Form.UNWRAPPED)).find()) {
            counts.merge("(sender unreadable, " + type + ")", 1, Integer::sum);
        }
    }
}
