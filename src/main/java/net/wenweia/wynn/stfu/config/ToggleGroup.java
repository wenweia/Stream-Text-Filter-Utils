package net.wenweia.wynn.stfu.config;

import java.util.Arrays;
import java.util.List;

/**
 * A section heading or a parent row. It has no value of its own: it shows the state of the rows under
 * it, those of nested groups included.
 */
public enum ToggleGroup {
    GLOBAL("Global Toggles"),
    ALLOW(
            "Who will this mod allow past its filters?",
            "allowed",
            "These people will get past your filters."),
    CHAT("What will this mod filter from chat?", "hidden", "These messages will not show in chat."),
    STAFF(CHAT, "Staff Messages"),
    PARTY(CHAT, "Party Messages"),
    LOCAL(CHAT, "Local Messages"),
    GUILD(CHAT, "Guild Messages"),
    STORE(CHAT, "Store Messages"),
    SYSTEM(CHAT, "System Messages"),
    GAMEPLAY(
            "Will this mod filter anything besides chat?",
            "hidden",
            "These things will not show in-game."),
    DISGUISE("Who will your viewers see?", "active", "These features will hide your identity.");

    /** What a group shows. */
    public enum State {
        ON,
        OFF,
        MIXED
    }

    public final ToggleGroup parent;
    public final String label;

    /** What ON means for the rows of this group, or null if only they can say. */
    public final String tooltip;

    /** A section without a tooltip. */
    ToggleGroup(String label) {
        this.parent = null;
        this.label = label;
        this.tooltip = null;
    }

    /** A section. {@code clarification} has to fit on one line of the tooltip. */
    ToggleGroup(String label, String on, String clarification) {
        this.parent = null;
        this.label = label;
        this.tooltip = TooltipText.of("ON means " + on + ".", "i.e. " + clarification);
    }

    /** A parent row in {@code parent}. */
    ToggleGroup(ToggleGroup parent, String label) {
        this.parent = parent;
        this.label = label;
        this.tooltip = parent.tooltip;
    }

    /**
     * Whether the group has a button. The rows of the other two have nothing in common, so nobody
     * would want to switch them together.
     */
    public boolean clickable() {
        return this != GLOBAL && this != DISGUISE;
    }

    /** Every row in this group and in the groups nested in it. */
    public List<Toggle> rows() {
        return Arrays.stream(Toggle.values()).filter(row -> contains(row.group)).toList();
    }

    private boolean contains(ToggleGroup group) {
        for (ToggleGroup at = group; at != null; at = at.parent) {
            if (at == this) return true;
        }
        return false;
    }

    /** Locked rows do not count: they always show OFF, which would leave this on a mix for good. */
    public State state(StfuConfig config) {
        List<Toggle> rows = rows().stream().filter(row -> RowNotes.lockOf(row) == null).toList();
        long on = rows.stream().filter(config::isOn).count();
        if (on == 0) return State.OFF;
        return on == rows.size() ? State.ON : State.MIXED;
    }

    /** From a mix to all on, then all off, then back to the last mix, if there was one. */
    public void click(StfuConfig config) {
        List<Toggle> rows = rows();
        switch (state(config)) {
            case MIXED -> {
                for (ToggleGroup group : values()) {
                    if (contains(group) && group.state(config) == State.MIXED)
                        config.rememberMix(group);
                }
                config.setAll(rows, rows);
            }
            case ON -> config.setAll(rows, List.of());
            case OFF -> {
                List<Toggle> mix = config.mix(this);
                config.setAll(rows, mix.isEmpty() ? rows : mix);
            }
        }
    }
}
