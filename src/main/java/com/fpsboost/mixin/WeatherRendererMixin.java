package com.fpsboost.mixin;

import com.fpsboost.FPSBoostMod;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skip weather particle rendering — rain/snow eats a LOT of FPS.
 */
@Mixin(WeatherEffectRenderer.class)
public class WeatherRendererMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void fpsboost$skipWeather(CallbackInfo ci) {
        try {
            FPSBoostMod mod = FPSBoostMod.getInstance();
            if (mod != null && mod.isEnabled()) {
                // Skip weather rendering entirely — huge FPS gain in rain/snow
                ci.cancel();
            }
        } catch (Exception ignored) {}
    }
}
