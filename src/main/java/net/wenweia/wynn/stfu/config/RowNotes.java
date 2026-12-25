package net.wenweia.wynn.stfu.config;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Why a row cannot do its job right now, such as a Wynntils setting that is off. The screen greys
 * such a row and shows the note above its tooltip. The row can still be clicked, unless
 * it is locked.
 */
public final class RowNotes {

    /** Stands for whose mod it is, such as "Returners'", in a note or a tooltip. */
    public static final String GUILDS = "[guild's]";

    /** Stands for which guild mods' Discord messages count as guild chat, in a tooltip. */
    public static final String DISCORD = "[discord]";

    /** Stands for the installed mods whose join messages STFU can hide, in a tooltip. */
    public static final String MOTDS = "[motds]";

    private static final Map<Toggle, Supplier<String>> NOTES = new EnumMap<>(Toggle.class);
    private static final Map<Toggle, Supplier<String>> LOCKS = new EnumMap<>(Toggle.class);
    private static final Map<Toggle, Supplier<String>> FOOTNOTES = new EnumMap<>(Toggle.class);

    private static Supplier<String> reply =
            () ->
                    TooltipText.disabled(
                            "Autoresponders are potentially against rule 2, and are unavailable"
                                    + " until Wynn's staff decide on a potential Media exemption.");

    /** What {@link #GUILDS}, {@link #DISCORD} and {@link #MOTDS} stand for. */
    private static final Map<String, Supplier<String>> TEXTS = new HashMap<>();

    private RowNotes() {}

    /** Asks {@code note} each time the row is drawn. It gives null while the row works. */
    public static void register(Toggle row, Supplier<String> note) {
        NOTES.put(row, note);
    }

    /** As {@link #register}, for a row that is of no use at all while it has this note. */
    public static void registerLock(Toggle row, Supplier<String> note) {
        LOCKS.put(row, note);
    }

    /** Something to know about a row that works. It goes below the tooltip and greys nothing. */
    public static void registerFootnote(Toggle row, Supplier<String> note) {
        FOOTNOTES.put(row, note);
    }

    /** As {@link #registerLock}, for the "Respond With" box. */
    public static void registerReply(Supplier<String> note) {
        reply = note;
    }

    /** {@code text} gives what {@code placeholder}, one of the constants above, stands for. */
    public static void registerText(String placeholder, Supplier<String> text) {
        TEXTS.put(placeholder, text);
    }

    /** The note for a row that needs a setting of Wynntils. */
    public static String settingOff(String setting) {
        return TooltipText.disabled(
                "This depends on Wynntils '" + setting + "' setting, which is off.");
    }

    /** The note for a row that needs other mods. {@code all} is whether it has none of them. */
    public static String modsMissing(List<String> missing, boolean all) {
        String why =
                "This depends on mods that are not installed: " + String.join(" & ", missing) + ".";
        return all ? TooltipText.disabled(why) : TooltipText.limited(why);
    }

    /** The note for a row whose command, given without its slash, gets answers STFU cannot read. */
    public static String commandUnclear(String command) {
        return TooltipText.limited(
                "This depends on Wynn's §o/"
                        + command
                        + " §7command, which is responding in unexpected ways.");
    }

    /** All that the screen shows for {@code row} under the mouse. */
    public static String tooltipOf(Toggle row) {
        String tooltip =
                TooltipText.withFootnote(
                        TooltipText.withWarning(of(row), row.tooltip), ask(FOOTNOTES.get(row)));
        for (Map.Entry<String, Supplier<String>> text : TEXTS.entrySet()) {
            tooltip = tooltip.replace(text.getKey(), text.getValue().get());
        }
        return tooltip;
    }

    /** Why the "Respond With" box is locked, or null while it is not. */
    public static String ofReply() {
        return reply.get();
    }

    /** Why {@code row} cannot do its job now, or null while it can. */
    public static String of(Toggle row) {
        String lock = lockOf(row);
        return lock == null ? ask(NOTES.get(row)) : lock;
    }

    /** The same, but only if {@code row} is locked. */
    public static String lockOf(Toggle row) {
        return ask(LOCKS.get(row));
    }

    private static String ask(Supplier<String> note) {
        return note == null ? null : note.get();
    }
}
