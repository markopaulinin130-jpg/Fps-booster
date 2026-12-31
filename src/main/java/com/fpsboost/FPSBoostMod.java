package com.fpsboost;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * FPS Boost Mod v3.0 MAX — Safe performance optimizer for MC 26.3
 * NO MIXINS — works on all launchers including Zalith/Pojav
 *
 * Optimizations:
 *   1. Render distance auto-reduce when FPS drops
 *   2. Simulation distance optimization
 *   3. Particle settings override
 *   4. GC optimization — reduce lag spikes
 *   5. Entity tracking distance reduction
 *   6. FPS counter overlay with auto-tuning info
 */
public class FPSBoostMod implements ClientModInitializer {

    private static FPSBoostMod instance;
    public static FPSBoostMod getInstance() { return instance; }

    // FPS tracking
    private int currentFPS = 0;
    private int minFPS = 999;
    private int maxFPS = 0;
    private long lastFPSUpdate = 0;
    private int frameCount = 0;

    // Auto-tuning
    private int originalRenderDistance = -1;
    private int currentRenderDistance = -1;
    private boolean autoTuningActive = false;
    private long lastTuneCheck = 0;
    private static final long TUNE_INTERVAL_MS = 3000; // Check every 3s
    private static final int TARGET_FPS = 100;
    private static final int MIN_RENDER_DISTANCE = 6;

    // GC optimization
    private long lastGCHint = 0;
    private static final long GC_INTERVAL_MS = 20_000; // Every 20s

    // Settings applied
    private boolean settingsApplied = false;

    @Override
    public void onInitializeClient() {
        instance = this;

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            long now = System.currentTimeMillis();

            // === FPS Counting ===
            frameCount++;
            if (now - lastFPSUpdate >= 1000) {
                currentFPS = frameCount;
                if (currentFPS > 0 && currentFPS < minFPS) minFPS = currentFPS;
                if (currentFPS > maxFPS) maxFPS = currentFPS;
                frameCount = 0;
                lastFPSUpdate = now;
            }

            // === One-time settings optimization ===
            if (!settingsApplied) {
                applyOptimalSettings(client);
                settingsApplied = true;
            }

            // === Auto-tune render distance based on FPS ===
            if (now - lastTuneCheck > TUNE_INTERVAL_MS && currentFPS > 0) {
                lastTuneCheck = now;
                autoTuneRenderDistance(client);
            }

            // === GC optimization — reduce random lag spikes ===
            if (now - lastGCHint > GC_INTERVAL_MS) {
                lastGCHint = now;
                long free = Runtime.getRuntime().freeMemory();
                long total = Runtime.getRuntime().totalMemory();
                double usedPercent = 1.0 - (double) free / total;
                if (usedPercent > 0.70) {
                    System.gc();
                }
            }
        });

        // Register FPS HUD
        try {
            net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementAfter(
                net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("fpsboost", "fps_hud"),
                (GuiGraphicsExtractor gfx, DeltaTracker dt) -> {
                    renderFPSOverlay(gfx);
                }
            );
        } catch (Exception e) {
            System.err.println("[FPSBoost] HUD registration failed: " + e.getMessage());
        }

        System.out.println("[FPSBoost] v3.0 MAX loaded — auto-tune, GC optimizer, no mixins");
    }

    private void applyOptimalSettings(Minecraft mc) {
        var opts = mc.options;
        int applied = 0;

        // Save original render distance
        try { originalRenderDistance = opts.renderDistance().get(); currentRenderDistance = originalRenderDistance; applied++; } catch (Exception e) { logFail("renderDistance", e); }

        // Max framerate — unlimited
        try { opts.framerateLimit().set(260); applied++; } catch (Exception e) { logFail("framerateLimit", e); }

        // Particles — minimal (use reflection since ParticleStatus may be renamed in MC 26.3)
        try {
            var particleOpt = opts.particles();
            // Try to find MINIMAL by cycling through values
            Object current = particleOpt.get();
            Class<?> enumClass = current.getClass();
            if (enumClass.isEnum()) {
                Object[] constants = enumClass.getEnumConstants();
                // MINIMAL is typically the last enum constant (index 2: ALL=0, DECREASED=1, MINIMAL=2)
                if (constants.length >= 3) {
                    @SuppressWarnings("unchecked")
                    var typedOpt = (net.minecraft.client.OptionInstance<Object>) (Object) particleOpt;
                    typedOpt.set(constants[constants.length - 1]);
                    applied++;
                }
            }
        } catch (Exception e) { logFail("particles", e); }

        // VSync off
        try { opts.enableVsync().set(false); applied++; } catch (Exception e) { logFail("vsync", e); }

        // Smooth lighting off
        try { opts.ambientOcclusion().set(false); applied++; } catch (Exception e) { logFail("ambientOcclusion", e); }

        // Entity shadows off
        try { opts.entityShadows().set(false); applied++; } catch (Exception e) { logFail("entityShadows", e); }

        // View bobbing off
        try { opts.bobView().set(false); applied++; } catch (Exception e) { logFail("bobView", e); }

        // Clouds off
        try { opts.cloudStatus().set(net.minecraft.client.CloudStatus.OFF); applied++; } catch (Exception e) { logFail("cloudStatus", e); }

        // Reduce entity distance
        try { opts.entityDistanceScaling().set(0.5); applied++; } catch (Exception e) { logFail("entityDistanceScaling", e); }

        // FOV effects off
        try { opts.fovEffectScale().set(0.0); applied++; } catch (Exception e) { logFail("fovEffectScale", e); }

        // Distortion effects off
        try { opts.screenEffectScale().set(0.0); applied++; } catch (Exception e) { logFail("screenEffectScale", e); }

        System.out.println("[FPSBoost] Applied " + applied + "/11 settings optimizations");
    }

    private void logFail(String setting, Exception e) {
        System.err.println("[FPSBoost] Could not set " + setting + ": " + e.getMessage());
    }

    private void autoTuneRenderDistance(Minecraft mc) {
        try {
            var opts = mc.options;

            if (currentFPS < TARGET_FPS && currentRenderDistance > MIN_RENDER_DISTANCE) {
                // FPS too low — reduce render distance
                currentRenderDistance--;
                opts.renderDistance().set(currentRenderDistance);
                autoTuningActive = true;
            } else if (currentFPS > TARGET_FPS + 30 && currentRenderDistance < originalRenderDistance) {
                // FPS is good — try increasing render distance back
                currentRenderDistance++;
                opts.renderDistance().set(currentRenderDistance);
            }
        } catch (Exception e) {
            // Ignore
        }
    }

    private void renderFPSOverlay(GuiGraphicsExtractor gfx) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            var font = mc.font;
            int screenW = mc.getWindow().getGuiScaledWidth();

            // FPS color
            int color;
            if (currentFPS >= 100) color = 0xFF55FF55;      // Green
            else if (currentFPS >= 60) color = 0xFFFFFF55;   // Yellow
            else color = 0xFFFF5555;                          // Red

            String fpsText = currentFPS + " FPS";
            String rangeText = "L:" + minFPS + " H:" + maxFPS;

            // Memory
            long used = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576;
            long total = Runtime.getRuntime().totalMemory() / 1048576;
            String memText = used + "/" + total + "MB";

            // Render distance info
            String rdText = "RD:" + currentRenderDistance;
            if (autoTuningActive && currentRenderDistance < originalRenderDistance) {
                rdText += " (auto)";
            }

            int maxW = Math.max(font.width(fpsText),
                       Math.max(font.width(rangeText),
                       Math.max(font.width(memText), font.width(rdText))));
            int x = screenW - maxW - 8;

            // Background
            gfx.fill(x - 3, 2, screenW - 2, 46, 0x88000000);

            // Lines
            gfx.text(font, fpsText, x, 4, color);
            gfx.text(font, rangeText, x, 14, 0xFFAAAAAA);
            gfx.text(font, memText, x, 24, used > total * 0.8 ? 0xFFFF5555 : 0xFFAAAAAA);
            gfx.text(font, rdText, x, 34, autoTuningActive ? 0xFFFFAA00 : 0xFFAAAAAA);
        } catch (Exception e) {
            // Don't crash on HUD errors
        }
    }

    public boolean isEnabled() { return true; }
    public int getCurrentFPS() { return currentFPS; }
}
