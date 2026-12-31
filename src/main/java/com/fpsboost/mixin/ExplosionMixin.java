package com.fpsboost.mixin;

import com.fpsboost.FPSBoostMod;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Throttle explosion particles — explosions near farms cause massive FPS drops.
 */
@Mixin(ParticleEngine.class)
public class ExplosionMixin {

    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void fpsboost$throttleParticleTick(CallbackInfo ci) {
        try {
            FPSBoostMod mod = FPSBoostMod.getInstance();
            if (mod == null || !mod.isEnabled()) return;
            // Particle tick still runs, but createParticle is already throttled
            // This hook is here for future expansion
        } catch (Exception ignored) {}
    }
}
