package net.wenweia.wynn.stfu.ui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.wenweia.wynn.stfu.config.RowNotes;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;
import net.wenweia.wynn.stfu.config.ToggleGroup;
import net.wenweia.wynn.stfu.config.TooltipText;

/** The scrolling part of the settings screen, laid out from the order of {@link Toggle}. */
final class ToggleList extends ContainerObjectSelectionList<ToggleList.Entry> {

    private static final int ENTRY_HEIGHT = 24;
    private static final int ROW_WIDTH = 340;
    private static final int BUTTON_WIDTH = 50;
    private static final int INDENT = 16;
    private static final int TOOLTIP_WIDTH = 220;

    private final StfuConfig config = StfuConfig.current();
    private final Font font;

    /** What this frame is drawn with, which the widgets in the entries need too. */
    private int mouseX;

    private int mouseY;
    private float partialTick;

    ToggleList(Minecraft minecraft, Font font, int width, HeaderAndFooterLayout layout) {
        super(minecraft, width, layout.getContentHeight(), layout.getHeaderHeight(), ENTRY_HEIGHT);
        this.font = font;

        ToggleGroup section = null;
        ToggleGroup group = null;
        for (Toggle row : Toggle.values()) {
            ToggleGroup rowSection = row.group.parent == null ? row.group : row.group.parent;
            if (rowSection != section) {
                section = rowSection;
                addEntry(new Heading(section));
            }
            if (row.group != group && row.group != section) addEntry(new Parent(row.group));
            group = row.group;
            addEntry(new Row(row));
            if (row == Toggle.DIRECT_MESSAGES) {
                addEntry(
                        new TextBox(
                                "Respond With:",
                                INDENT,
                                null,
                                StfuConfig.MAX_REPLY,
                                config.reply(),
                                config::setReply,
                                RowNotes::ofReply));
            }
            if (row == Toggle.ALLOW_MEDIA) {
                addEntry(
                        new TextBox(
                                "Custom",
                                0,
                                TooltipText.of(
                                        "A custom allowlist for enabled filters.",
                                        "Usernames specified here, separated with commas, will be"
                                                + " allowed past enabled filters."),
                                StfuConfig.MAX_CUSTOM_LIST,
                                config.customList(),
                                config::setCustomList,
                                () -> null));
            }
            if (row == Toggle.DISGUISE) {
                addEntry(
                        new TextBox(
                                "Your Main's Name:",
                                INDENT,
                                TooltipText.withFootnote(
                                        TooltipText.of(
                                                "The account your viewers will see.",
                                                "This MUST be YOUR media account."),
                                        TooltipText.restricted(
                                                "For the purposes of compliance with rule 10,"
                                                        + " this is restricted to media"
                                                        + " accounts.")),
                                StfuConfig.MAX_NAME,
                                config.mainName(),
                                config::setMainName,
                                () -> RowNotes.lockOf(row)));
            }
        }
    }

    @Override
    public int getRowWidth() {
        // The narrowest screen is 320.
        return Math.min(ROW_WIDTH, getWidth());
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.partialTick = partialTick;
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        Entry hovered = getHovered();
        String tooltip = hovered == null ? null : hovered.tooltip();
        if (tooltip != null) {
            graphics.setTooltipForNextFrame(
                    font.split(Component.literal(tooltip), TOOLTIP_WIDTH), mouseX, mouseY);
        }
    }

    private static Component stateText(ToggleGroup.State state) {
        return switch (state) {
            case ON -> Component.literal("ON").withStyle(ChatFormatting.GREEN);
            case OFF -> Component.literal("OFF").withStyle(ChatFormatting.RED);
            case MIXED -> Component.literal("~").withStyle(ChatFormatting.YELLOW);
        };
    }

    /** {@code note} says why a line does not work, and is null while it does. */
    private static ChatFormatting labelColour(String note) {
        return note == null ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY;
    }

    /** One line of the list: text, and at most one widget at the right edge. */
    abstract class Entry extends ContainerObjectSelectionList.Entry<Entry> {

        /** The widget, or null. */
        abstract AbstractWidget widget();

        /** The text shown while the mouse is on this line, or null. */
        String tooltip() {
            return null;
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return widget() == null ? List.of() : List.of(widget());
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return widget() == null ? List.of() : List.of(widget());
        }

        final void drawText(GuiGraphics graphics, String text, int indent, ChatFormatting colour) {
            graphics.drawString(
                    font,
                    Component.literal(text).withStyle(colour),
                    getContentX() + indent,
                    getContentY() + 6,
                    -1);
        }

        final void drawWidget(GuiGraphics graphics) {
            AbstractWidget widget = widget();
            if (widget == null) return;
            widget.setPosition(getContentRight() - widget.getWidth(), getContentY());
            widget.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    /** A line with an ON, OFF or ~ button, which is worked out anew for each frame. */
    private abstract class ButtonEntry extends Entry {

        private final Button button;

        ButtonEntry(String label) {
            String spoken = ChatFormatting.stripFormatting(label);
            button =
                    Button.builder(Component.empty(), pressed -> click())
                            .size(BUTTON_WIDTH, 20)
                            .createNarration(
                                    state -> Component.literal(spoken + ": ").append(state.get()))
                            .build();
        }

        abstract ToggleGroup.State state();

        abstract void click();

        @Override
        AbstractWidget widget() {
            return button;
        }

        final void drawLabelAndButton(
                GuiGraphics graphics, String label, int indent, ChatFormatting colour) {
            drawText(graphics, label, indent, colour);
            drawButton(graphics);
        }

        /** Whether the button cannot be clicked. */
        boolean locked() {
            return false;
        }

        final void drawButton(GuiGraphics graphics) {
            button.setMessage(stateText(state()));
            button.active = !locked();
            drawWidget(graphics);
        }
    }

    /** A line whose button stands for every row in a group. */
    private abstract class GroupEntry extends ButtonEntry {

        final ToggleGroup group;

        GroupEntry(ToggleGroup group) {
            super(group.label);
            this.group = group;
        }

        @Override
        final String tooltip() {
            return group.tooltip;
        }

        @Override
        final ToggleGroup.State state() {
            return group.state(config);
        }

        @Override
        final void click() {
            group.click(config);
        }
    }

    /** A section heading, with a button for the whole section if {@link ToggleGroup#clickable}. */
    private final class Heading extends GroupEntry {

        Heading(ToggleGroup group) {
            super(group);
        }

        @Override
        AbstractWidget widget() {
            return group.clickable() ? super.widget() : null;
        }

        @Override
        public void renderContent(
                GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float a) {
            MutableComponent text =
                    Component.literal("— " + group.label + " —")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            // Centred in the space the button leaves, so a long heading never runs under it.
            int right = getContentRight() - (group.clickable() ? BUTTON_WIDTH : 0);
            graphics.drawCenteredString(
                    font, text, (getContentX() + right) / 2, getContentY() + 6, -1);
            if (group.clickable()) drawButton(graphics);
        }
    }

    /** A parent row, such as Guild Messages. */
    private final class Parent extends GroupEntry {

        Parent(ToggleGroup group) {
            super(group);
        }

        @Override
        public void renderContent(
                GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float a) {
            drawLabelAndButton(graphics, group.label, 0, ChatFormatting.WHITE);
        }
    }

    private final class Row extends ButtonEntry {

        private final Toggle row;

        Row(Toggle row) {
            super(row.label);
            this.row = row;
        }

        @Override
        ToggleGroup.State state() {
            // Your choice is kept for when the row unlocks, such as on another account.
            return !locked() && config.isOn(row) ? ToggleGroup.State.ON : ToggleGroup.State.OFF;
        }

        @Override
        void click() {
            config.flip(row);
        }

        @Override
        boolean locked() {
            return RowNotes.lockOf(row) != null;
        }

        @Override
        String tooltip() {
            return RowNotes.tooltipOf(row);
        }

        @Override
        public void renderContent(
                GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float a) {
            drawLabelAndButton(
                    graphics,
                    row.label,
                    row.group.parent == null ? 0 : INDENT,
                    labelColour(RowNotes.of(row)));
        }
    }

    /** A line with a text box. It is indented if it belongs to the row above it. */
    private final class TextBox extends Entry {

        private final String label;
        private final int indent;
        private final String tooltip;
        private final Supplier<String> lock;
        private final EditBox box;

        /**
         * {@code tooltip} may be null. {@code lock} says why the box is locked, or gives null while
         * it is not.
         */
        TextBox(
                String label,
                int indent,
                String tooltip,
                int maxLength,
                String value,
                Consumer<String> onChange,
                Supplier<String> lock) {
            this.label = label;
            this.indent = indent;
            this.tooltip = tooltip;
            this.lock = lock;
            box = new EditBox(font, 200, 20, Component.literal(label));
            box.setMaxLength(maxLength);
            box.setValue(value);
            box.moveCursorToStart(false);
            box.setResponder(onChange);
        }

        @Override
        AbstractWidget widget() {
            return box;
        }

        @Override
        String tooltip() {
            return TooltipText.withWarning(lock.get(), tooltip);
        }

        @Override
        public void renderContent(
                GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float a) {
            String note = lock.get();
            box.active = note == null;
            box.setEditable(note == null);
            drawText(graphics, label, indent, labelColour(note));
            drawWidget(graphics);
        }
    }
}
