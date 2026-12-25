package net.wenweia.wynn.stfu.integrations.hooks;

import com.wynntils.handlers.chat.type.RecipientType;
import java.util.List;
import java.util.function.Predicate;
import net.wenweia.wynn.stfu.chat.ChatLine;
import net.wenweia.wynn.stfu.config.Toggle;

/**
 * What other mods say when you join, by a piece of its text. Leave out errors, account prompts and
 * privacy notices. Wynntils and vetsmod are not here: {@code BorrowedSettings} turns theirs off.
 */
final class SimpleMotds implements ModHook {

    private record Mod(String id, String name, List<String> texts) {}

    /** By name, in the order in which the tooltip lists them. */
    private static final List<Mod> MODS =
            List.of(
                    mod(
                            "avoutils",
                            "AvoUtils",
                            "Update available: v",
                            "A previously downloaded update ("),
                    mod("guildapi", "Guild API", "[Guild Api] You are running build v"),
                    mod(
                            "verge",
                            "Verge",
                            " is available. [Update]",
                            " is available. Update it through your launcher."),
                    mod(
                            "wynnvp",
                            "Voices of Wynn",
                            "[Voices of Wynn] A new version of",
                            "[Voices of Wynn] Fun fact:",
                            "To download it directly, click here",
                            "To see the changelog, click here"),
                    mod(
                            "world_event_tracker",
                            "World Event Tracker",
                            "Connecting to chat server...",
                            "Successfully connected to chat server."),
                    mod(
                            "wynnaspects",
                            "WynnAspects",
                            "A new WynnAspects version is available:",
                            "Successfully connected to WynnAspects!"),
                    mod(
                            "wynnchayuan",
                            "WynnChaYuan",
                            "New translations are available.",
                            "Full changelog under settings (/wcy)"),
                    mod(
                            "wynnextras",
                            "WynnExtras",
                            "A new version of WynnExtras is available:",
                            "You are using a test version for 26.4"),
                    mod(
                            "wynnlodgrabber",
                            "WynnLODGrabber",
                            "Use /wynnlod force to reinstall for this server."),
                    mod("wynnmod", "wynnmod", "Commands: /wynnmod command", "Join wynnmod discord"),
                    mod("wynn_runica", "WynnRunica", "[WynnRunica] Доступна новая версия"),
                    mod("wynnventory", "Wynnventory", "New version available: "));

    private static Mod mod(String id, String name, String... texts) {
        return new Mod(id, name, List.of(texts));
    }

    /** The names of those that are installed. {@code isInstalled} takes an id. */
    static List<String> installed(Predicate<String> isInstalled) {
        return MODS.stream().filter(mod -> isInstalled.test(mod.id())).map(Mod::name).toList();
    }

    @Override
    public Toggle classify(ChatLine line) {
        // Never a player's line, or anyone could hide what they say behind one of these.
        if (line.type() != RecipientType.INFO) return null;
        String text = line.text(ChatLine.Form.PLAIN).replaceAll("\\s+", " ");
        return MODS.stream().flatMap(mod -> mod.texts().stream()).anyMatch(text::contains)
                ? Toggle.MOD_MOTDS
                : null;
    }
}
