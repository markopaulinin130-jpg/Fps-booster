package com.fpsboost.mixin;

import com.fpsboost.FPSBoostMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Block entity render culling — skip rendering distant block entities.
 * HUGE gain near farms with many hoppers, chests, furnaces, etc.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityRenderMixin {

    @Inject(method = "tryRender", at = @At("HEAD"), cancellable = true, require = 0)
    private <E extends BlockEntity> void fpsboost$cullDistantBlockEntities(
            E blockEntity, CallbackInfo ci) {
        try {
            FPSBoostMod mod = FPSBoostMod.getInstance();
            if (mod == null || !mod.isEnabled()) return;

            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            var pos = blockEntity.getBlockPos();
            double dx = mc.player.getX() - pos.getX();
            double dy = mc.player.getY() - pos.getY();
            double dz = mc.player.getZ() - pos.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;

            // Block entities beyond 24 blocks don't render (aggressive)
            if (!mod.shouldRenderBlockEntity(distSq)) {
                ci.cancel();
            }
        } catch (Exception ignored) {}
    }
}
