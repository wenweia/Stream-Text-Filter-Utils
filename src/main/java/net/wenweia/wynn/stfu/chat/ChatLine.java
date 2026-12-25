package net.wenweia.wynn.stfu.chat;

import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.chat.type.RecipientType;
import com.wynntils.utils.mc.StyledTextUtils;
import net.minecraft.network.chat.Component;
import net.wenweia.wynn.stfu.domain.identity.Names;
import net.wenweia.wynn.stfu.domain.identity.Sender;

/** One chat line. Each form of its text is worked out once, when it is first asked for. */
public final class ChatLine {

    /** Which form of a line's text a pattern is for. */
    public enum Form {
        /** With § codes. For blocks of several lines, from which {@link #UNWRAPPED} loses text. */
        RAW,
        /** With § codes, and with the line breaks that Wynncraft put in to fit it taken out. */
        UNWRAPPED,
        /** {@link #UNWRAPPED} without § codes. */
        PLAIN
    }

    private final StyledText message;
    private final RecipientType type;

    private String raw;
    private StyledText unwrapped;
    private String plain;
    private Sender sender;
    private boolean senderRead;

    public ChatLine(StyledText message, RecipientType type) {
        this.message = message;
        this.type = type;
    }

    /** The line as the chat window takes it. */
    public Component component() {
        return message.getComponent();
    }

    /** What Wynntils takes the line for. */
    public RecipientType type() {
        return type;
    }

    public String text(Form form) {
        return switch (form) {
            case RAW -> {
                if (raw == null) raw = message.stripAlignment().getString();
                yield raw;
            }
            case UNWRAPPED -> unwrapped().getString();
            case PLAIN -> {
                if (plain == null) plain = unwrapped().getStringWithoutFormatting();
                yield plain;
            }
        };
    }

    /** {@link Form#UNWRAPPED} with its styles, clicks and hovers. */
    public StyledText unwrapped() {
        if (unwrapped == null) unwrapped = StyledTextUtils.unwrap(message).stripAlignment();
        return unwrapped;
    }

    /** The player the line is from, or null if it is not from one or cannot be read. */
    public Sender sender() {
        if (!senderRead) {
            sender = SenderResolver.resolve(this);
            senderRead = true;
        }
        return sender;
    }

    /** The real name of the player the line is from, or null. */
    public String senderName() {
        return sender() == null ? null : sender().name();
    }

    /** Whether this is a direct message that you sent. */
    boolean isOutgoing() {
        return type == RecipientType.PRIVATE && Names.isMe(senderName());
    }
}
