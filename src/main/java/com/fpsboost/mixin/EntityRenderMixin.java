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
 * Entity render culling v2.0 MAX — aggressive multi-layer culling.
 * 1. Distance culling (32 blocks)
 * 2. Frustum culling (behind camera)
 * 3. Invisible entity skip
 * 4. Item entity limit (max 20 visible)
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private <E extends Entity> void fpsboost$cullEntities(E entity, double camX, double camY, double camZ, CallbackInfoReturnable<Boolean> cir) {
        try {
            FPSBoostMod mod = FPSBoostMod.getInstance();
            if (mod == null || !mod.isEnabled()) return;

            // Never cull players
            if (entity instanceof net.minecraft.world.entity.player.Player) return;

            // 1. Skip invisible entities
            if (mod.shouldSkipInvisible() && entity.isInvisible()) {
                cir.setReturnValue(false);
                return;
            }

            double dx = camX - entity.getX();
            double dy = camY - entity.getY();
            double dz = camZ - entity.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;

            // 2. Distance culling
            if (!mod.shouldRenderEntity(distSq)) {
                cir.setReturnValue(false);
                return;
            }

            // 3. Frustum culling — skip entities behind camera (>16 blocks away)
            if (mod.isEntityBehindCamera(entity.getX(), entity.getY(), entity.getZ())) {
                cir.setReturnValue(false);
                return;
            }

            // 4. Item entity limit — cap rendered items on ground
            if (entity instanceof net.minecraft.world.entity.item.ItemEntity) {
                if (!mod.shouldRenderItemEntity()) {
                    cir.setReturnValue(false);
                    return;
                }
            }
        } catch (Exception ignored) {}
    }
}
