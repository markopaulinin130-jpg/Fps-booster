package com.fpsboost.mixin;

import com.fpsboost.FPSBoostMod;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Particle reduction — randomly skip particles to save GPU time.
 * Big performance gain near farms, water, lava, redstone.
 */
@Mixin(ParticleEngine.class)
public class ParticleMixin {

    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void fpsboost$reduceParticles(ParticleOptions options, double x, double y, double z,
            double dx, double dy, double dz, CallbackInfo ci) {
        try {
            FPSBoostMod mod = FPSBoostMod.getInstance();
            if (mod != null && !mod.shouldSpawnParticle()) {
                ci.cancel();
            }
        } catch (Exception ignored) {}
    }
}
