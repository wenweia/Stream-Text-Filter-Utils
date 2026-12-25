package net.wenweia.wynn.stfu.config;

/**
 * The layout of every tooltip in the settings: a warning, white text, dark grey details, then a
 * footnote. A warning is one red text, or a red or yellow title with a grey reason below it. A
 * footnote has such a title too.
 */
public final class TooltipText {

    private TooltipText() {}

    /** {@code details} may be null. */
    public static String of(String summary, String details) {
        return "§f" + summary + (details == null ? "" : "\n§8" + details);
    }

    /** Says that something does not work at all. */
    public static String disabled(String why) {
        return "§cFeature Disabled\n§7" + why;
    }

    /** Says that something works only in part, or not reliably. */
    public static String limited(String why) {
        return "§eFeature Limited\n§7" + why;
    }

    /** Says that something is not for everyone. */
    public static String restricted(String why) {
        return "§6Feature Restricted\n§7" + why;
    }

    /** Puts {@code footnote}, which may be null, below {@code tooltip}. */
    public static String withFootnote(String tooltip, String footnote) {
        return footnote == null ? tooltip : tooltip + "\n\n" + footnote;
    }

    /**
     * Puts {@code warning} on top of {@code tooltip}. Either may be null. The warning is red unless it
     * has its own colours.
     */
    public static String withWarning(String warning, String tooltip) {
        if (warning == null) return tooltip;
        String coloured = warning.startsWith("§") ? warning : "§c" + warning;
        return tooltip == null ? coloured : coloured + "\n" + tooltip;
    }
}
