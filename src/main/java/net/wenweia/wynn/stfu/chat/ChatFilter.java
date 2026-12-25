package net.wenweia.wynn.stfu.chat;

import com.wynntils.handlers.chat.event.ChatMessageEvent;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.util.LogOnce;

/**
 * Decides on every line that passes through Wynntils. Hiding one here takes it off the screen only:
 * Wynntils itself and vetsmod's Discord relay still get it.
 */
public final class ChatFilter {

    /** The rows that people you allow get past. */
    private static final Set<Toggle> FROM_ONE_PERSON =
            EnumSet.of(Toggle.DIRECT_MESSAGES, Toggle.LOCAL_CHAT, Toggle.GHOST_CHAT, Toggle.SHOUTS);

    /** The rows that leave a line about you alone. */
    private static final Set<Toggle> ABOUT_OTHERS =
            EnumSet.of(Toggle.GUILD_RAIDS, Toggle.OBJECTIVE_COMPLETIONS);

    private final LineClassifier classifier = new LineClassifier();
    private final SentCommands commands;
    private final List<Consumer<ChatLine>> observers;
    private final Function<ChatLine, Toggle> hooks;
    private final Predicate<String> allowed;
    private final Predicate<ChatLine> exempt;
    private final Consumer<ChatLine> onMessageHidden;
    private final OwnBombs ownBombs;

    /**
     * {@code observers} get every line that STFU did not ask for. {@code hooks} gives the row of
     * another mod's line, or null. {@code allowed} takes a sender's real name, or null if it could
     * not be read. {@code exempt} says which lines get past even {@link Toggle#DISABLE_ALL}. {@code
     * onMessageHidden} gets each direct message to you that is hidden. {@code show} puts a line on
     * the screen that was hidden before.
     */
    public ChatFilter(
            SentCommands commands,
            List<Consumer<ChatLine>> observers,
            Function<ChatLine, Toggle> hooks,
            Predicate<String> allowed,
            Predicate<ChatLine> exempt,
            Consumer<ChatLine> onMessageHidden,
            Consumer<ChatLine> show) {
        this.commands = commands;
        this.observers = observers;
        this.hooks = hooks;
        this.allowed = allowed;
        this.exempt = exempt;
        this.onMessageHidden = onMessageHidden;
        this.ownBombs = new OwnBombs(show);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onChat(ChatMessageEvent.Match event) {
        LogOnce.guard(
                "Filtering a chat line",
                () -> {
                    if (hides(new ChatLine(event.getMessage(), event.getRecipientType()))) {
                        event.cancelChat();
                    }
                });
    }

    boolean hides(ChatLine line) {
        Toggle ownRow = classifier.classify(line);
        if (commands.claims(line)) return true;
        observers.forEach(observer -> observer.accept(line));

        // vetsmod sends a staff message again if it does not see it arrive.
        if (line.isOutgoing()) return false;

        Toggle modRow = hooks.apply(line);
        Toggle row = modRow == null ? ownRow : modRow;
        if (row == null || Promotions.contain(line)) return false;
        if (FROM_ONE_PERSON.contains(row) && exempt.test(line)) return false;
        // The late gate hides the rest, but lines that vetsmod drew itself do not look like
        // Wynncraft's by then.
        boolean everything = Toggle.DISABLE_ALL.isActive();
        if (!everything && ABOUT_OTHERS.contains(row) && SenderResolver.namesYou(line)) {
            return false;
        }
        if (!everything && row == Toggle.BOMBS_HERE && row.isActive() && ownBombs.contain(line)) {
            return false;
        }
        boolean hidden =
                row.isActive()
                        && (everything
                                || !FROM_ONE_PERSON.contains(row)
                                || !allowed.test(line.senderName()));
        if (hidden && row == Toggle.DIRECT_MESSAGES) onMessageHidden.accept(line);
        return hidden || everything;
    }
}
