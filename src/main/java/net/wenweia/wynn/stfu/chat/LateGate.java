package net.wenweia.wynn.stfu.chat;

import com.google.common.collect.EvictingQueue;
import com.google.common.collect.Queues;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Managers;
import com.wynntils.core.text.StyledText;
import com.wynntils.mc.event.PacketEvent;
import com.wynntils.mc.event.SystemMessageEvent;
import com.wynntils.utils.mc.McUtils;
import java.util.Queue;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.util.LogOnce;

/**
 * The last check before a line reaches the chat window, for what {@link ChatFilter} cannot do. It
 * hides the rest of Wynncraft's lines for {@link Toggle#DISABLE_ALL}, which has to wait until vetsmod
 * has read the answers to its own commands. It also catches mods that write straight to the window.
 */
public final class LateGate {

    private static LateGate current;

    private final Function<ChatLine, Toggle> hooks;
    private final Predicate<ChatLine> exempt;

    /**
     * The lines that Wynncraft sent and that were not handled yet. The game handles a mod's own line
     * the same way, so this is all that tells the two apart. Packets arrive on another thread.
     */
    private final Queue<Component> packets = Queues.synchronizedQueue(EvictingQueue.create(256));

    /** The last line from Wynncraft. The very same object is what reaches the chat window. */
    private Component wynncrafts;

    /** Whether that line gets past {@link Toggle#DISABLE_ALL}. */
    private boolean isExempt;

    /** Both are the same as for {@link ChatFilter}, which has seen each line before. */
    public LateGate(Function<ChatLine, Toggle> hooks, Predicate<ChatLine> exempt) {
        this.hooks = hooks;
        this.exempt = exempt;
        current = this;
    }

    @SubscribeEvent
    public void onPacket(PacketEvent.PacketReceivedEvent<?> event) {
        if (event.getPacket() instanceof ClientboundSystemChatPacket chat && !chat.overlay()) {
            packets.add(chat.content());
        }
    }

    /** Last, because Wynntils and others can still replace the message until then. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onSystemChat(SystemMessageEvent.ChatReceivedEvent event) {
        StyledText text = event.getOriginalStyledText();
        if (!LogOnce.check("Finding a chat line's origin", () -> takePacket(text))) return;
        wynncrafts = event.getMessage();
        // As Wynncraft sent it, because by now others may have changed how it looks.
        isExempt =
                Toggle.DISABLE_ALL.isActive()
                        && LogOnce.check(
                                "Finding out whether a chat line gets past everything",
                                () -> isExempt(chatLine(text)));
    }

    private boolean isExempt(ChatLine line) {
        return exempt.test(line) || Promotions.contain(line);
    }

    private static ChatLine chatLine(StyledText text) {
        return new ChatLine(text, Handlers.Chat.getRecipientType(text));
    }

    /** Drops the older ones too: they were hidden before they got this far. */
    private boolean takePacket(StyledText text) {
        synchronized (packets) {
            int position = 0;
            for (Component packet : packets) {
                position++;
                if (!StyledText.fromComponent(packet).equals(text)) continue;
                for (int i = 0; i < position; i++) packets.remove();
                return true;
            }
            return false;
        }
    }

    /** Whether to keep {@code message} out of {@code window}. The mixin asks this. */
    public static boolean hides(ChatComponent window, Component message) {
        // Wynntils' chat tabs are windows too, and get each line again from the main one.
        if (current == null || window != McUtils.getChat()) return false;
        return LogOnce.check("The last check on a chat line", () -> current.hides(message));
    }

    private boolean hides(Component message) {
        if (!Managers.Connection.onServer()) return false;
        boolean everything = Toggle.DISABLE_ALL.isActive();
        if (message == wynncrafts) return everything && !isExempt;
        if (!everything && !Toggle.MOD_MOTDS.isActive()) return false;
        return hooks.apply(chatLine(StyledText.fromComponent(message))) == Toggle.MOD_MOTDS;
    }
}
