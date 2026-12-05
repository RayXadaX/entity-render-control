package dev.entityrendercontrol.mixin;

import dev.entityrendercontrol.RenderControl;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.entity.EntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class HandsRendererMixin {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void entityRenderControl$filterHands(CallbackInfo callback) {
        if (RenderControl.hidden(EntityTypes.PLAYER)) {
            callback.cancel();
        }
    }
}
