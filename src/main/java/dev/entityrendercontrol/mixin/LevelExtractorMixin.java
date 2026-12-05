package dev.entityrendercontrol.mixin;

import dev.entityrendercontrol.RenderControl;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelExtractor.class)
abstract class LevelExtractorMixin {
    @Inject(method = "isEntityVisible", at = @At("HEAD"), cancellable = true)
    private void entityRenderControl$filter(Entity entity, Frustum frustum, double x, double y, double z,
            float partialTick, long time, CallbackInfoReturnable<Boolean> callback) {
        if (RenderControl.hidden(entity.getType())) {
            callback.setReturnValue(false);
        }
    }
}
