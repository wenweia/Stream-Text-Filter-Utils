package net.wenweia.wynn.stfu.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.wenweia.wynn.stfu.chat.LateGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Asks {@link LateGate}. The priority puts it behind vetsmod's hook on the same method. */
@Mixin(value = ChatComponent.class, priority = 1500)
abstract class ChatComponentMixin {

    @Inject(
            method = "addMessage(Lnet/minecraft/network/chat/Component;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void stfu$hideLine(Component message, CallbackInfo ci) {
        if (LateGate.hides((ChatComponent) (Object) this, message)) ci.cancel();
    }
}
