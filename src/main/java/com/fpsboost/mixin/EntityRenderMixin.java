package com.fpsboost.mixin;

import com.fpsboost.FPSBoostMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Entity render culling — skip rendering entities that are far away.
 * This saves a LOT of GPU and CPU time near farms with many entities.
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void fpsboost$cullDistantEntities(Entity entity, double x, double y, double z,
            float yaw, float partialTicks, net.minecraft.client.gui.GuiGraphicsExtractor gfx,
            net.minecraft.client.renderer.MultiBufferSource bufferSource, int light,
            CallbackInfo ci) {
        try {
            FPSBoostMod mod = FPSBoostMod.getInstance();
            if (mod == null || !mod.isEnabled()) return;

            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            // Don't cull players or the local player
            if (entity instanceof net.minecraft.world.entity.player.Player) return;

            // Calculate distance squared
            double dx = mc.player.getX() - entity.getX();
            double dy = mc.player.getY() - entity.getY();
            double dz = mc.player.getZ() - entity.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;

            if (!mod.shouldRenderEntity(distSq)) {
                ci.cancel();
            }
        } catch (Exception ignored) {}
    }
}
