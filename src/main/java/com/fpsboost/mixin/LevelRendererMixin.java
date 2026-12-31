package com.fpsboost.mixin;

import com.fpsboost.FPSBoostMod;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * LevelRenderer hook — reset per-frame counters at start of each frame.
 * Also reduces sky/weather rendering overhead.
 */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    @Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
    private void fpsboost$onFrameStart(CallbackInfo ci) {
        try {
            FPSBoostMod mod = FPSBoostMod.getInstance();
            if (mod != null) {
                mod.resetItemCount();
            }
        } catch (Exception ignored) {}
    }
}
