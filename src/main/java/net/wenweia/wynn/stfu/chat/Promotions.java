package net.wenweia.wynn.stfu.chat;

import java.util.Optional;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;

/**
 * The tips in which Wynncraft advertises something that a viewer could buy on its store. No row hides
 * them, because they pay for the server. Wynntils has the same policy, in its {@code
 * MessageFilterFeature}, but its filter for tips makes no exception. The welcome message is hidden as
 * a whole, adverts and all.
 */
final class Promotions {

    private Promotions() {}

    /** Whether {@code line} is such an advert. What a player says never is. */
    static boolean contain(ChatLine line) {
        if (!LinePatterns.SYSTEM_TIP.matches(line)) return false;
        String text = line.text(ChatLine.Form.PLAIN);
        return LinePatterns.STORE_ADVERT.matcher(text + links(line)).find()
                && !LinePatterns.STORE_GIVEAWAY.matcher(text).find();
    }

    /** The addresses that a click on {@code line} opens, as "Click here" does not say where it goes. */
    private static String links(ChatLine line) {
        StringBuilder links = new StringBuilder();
        line.component()
                .visitWithoutResult(
                        (style, part) -> {
                            if (style.getClickEvent() instanceof ClickEvent.OpenUrl link) {
                                links.append(' ').append(link.uri());
                            }
                            return Optional.empty();
                        },
                        Style.EMPTY);
        return links.toString();
    }
}
