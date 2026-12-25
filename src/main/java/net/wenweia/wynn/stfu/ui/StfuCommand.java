package net.wenweia.wynn.stfu.ui;

import com.wynntils.core.components.Managers;
import com.wynntils.utils.mc.McUtils;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.wenweia.wynn.stfu.config.StfuConfig;
import net.wenweia.wynn.stfu.config.Toggle;

/** {@code /stfu} switches the mod on or off, and {@code /stfu config} opens the settings. */
public final class StfuCommand {

    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId();

    private StfuCommand() {}

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, buildContext) ->
                        dispatcher.register(
                                ClientCommandManager.literal("stfu")
                                        .executes(context -> flip())
                                        .then(
                                                ClientCommandManager.literal("config")
                                                        .executes(context -> openSettings()))));
    }

    private static int flip() {
        StfuConfig config = StfuConfig.current();
        config.flip(Toggle.DISABLE_STFU);
        boolean disabled = config.isOn(Toggle.DISABLE_STFU);
        // Not in the chat, which is being recorded, nor above the hotbar, where Wynncraft's health
        // bar would replace it at once.
        SystemToast.addOrUpdate(
                McUtils.toastManager(),
                TOAST,
                Component.literal(disabled ? "STFU is off" : "STFU is on")
                        .withStyle(disabled ? ChatFormatting.RED : ChatFormatting.GREEN),
                null);
        return 1;
    }

    private static int openSettings() {
        // The chat screen closes after this returns, and would close the settings with it.
        Managers.TickScheduler.scheduleNextTick(() -> McUtils.setScreen(new ConfigScreen(null)));
        return 1;
    }
}
