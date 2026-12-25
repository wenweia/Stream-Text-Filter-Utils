package net.wenweia.wynn.stfu.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.wenweia.wynn.stfu.gameplay.PlayerHider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Asks {@link PlayerHider}. Wynntils has its own switch for this, but Iris ignores that one when it
 * draws shadows, and it does ask here.
 */
@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void stfu$hidePlayer(
            Entity entity,
            Frustum culler,
            double cameraX,
            double cameraY,
            double cameraZ,
            float partialTicks,
            CallbackInfoReturnable<Boolean> cir) {
        if (PlayerHider.hides(entity)) cir.setReturnValue(false);
    }
}
