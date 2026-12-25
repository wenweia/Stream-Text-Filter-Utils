package net.wenweia.wynn.stfu.ui;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.wenweia.wynn.stfu.Stfu;

/** The settings screen. Its rows are in {@link Toggle}. */
public final class ConfigScreen extends Screen {

    private final Screen parent;
    private HeaderAndFooterLayout layout;
    private ToggleList list;

    /** {@code parent} is the screen to go back to, or null for the game. */
    public ConfigScreen(Screen parent) {
        super(Component.literal("Stream Text Filter Utils  v" + installedVersion()));
        this.parent = parent;
    }

    private static String installedVersion() {
        return FabricLoader.getInstance()
                .getModContainer(Stfu.MOD_ID)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("?");
    }

    @Override
    protected void init() {
        layout = new HeaderAndFooterLayout(this);
        layout.addTitleHeader(title, font);
        list = layout.addToContents(new ToggleList(minecraft, font, width, layout));
        layout.addToFooter(
                Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(200).build());
        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
    }

    @Override
    protected void repositionElements() {
        layout.arrangeElements();
        list.updateSize(width, layout);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
