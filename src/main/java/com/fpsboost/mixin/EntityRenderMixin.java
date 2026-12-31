package com.fpsboost.mixin;

import com.fpsboost.FPSBoostMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Entity render culling — skip rendering entities that are far away.
 * Saves GPU and CPU time near farms with many entities.
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private <E extends Entity> void fpsboost$cullDistantEntities(E entity, double camX, double camY, double camZ, CallbackInfoReturnable<Boolean> cir) {
        try {
            FPSBoostMod mod = FPSBoostMod.getInstance();
            if (mod == null || !mod.isEnabled()) return;

            // Don't cull players
            if (entity instanceof net.minecraft.world.entity.player.Player) return;

            double dx = camX - entity.getX();
            double dy = camY - entity.getY();
            double dz = camZ - entity.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;

            if (!mod.shouldRenderEntity(distSq)) {
                cir.setReturnValue(false);
            }
        } catch (Exception ignored) {}
    }
}
