package com.fpsboost;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * FPS Boost Mod v1.0 — Performance optimizer for MC 26.3
 *
 * Optimizations:
 *   1. Entity render distance culling — skip rendering distant entities
 *   2. Particle limiter — reduce particle count
 *   3. Chunk animation throttle — slow down block animations
 *   4. Garbage collection optimizer — reduce GC pauses
 *   5. FPS counter overlay
 */
public class FPSBoostMod implements ClientModInitializer {

    private static FPSBoostMod instance;
    public static FPSBoostMod getInstance() { return instance; }

    // Settings
    private boolean enabled = true;
    private boolean showFPS = true;
    private int entityRenderDistanceLimit = 48; // Skip entities beyond this
    private float particleMultiplier = 0.3f;    // 30% of particles
    private boolean reduceAnimations = true;

    // FPS tracking
    private final long[] frameTimes = new long[120];
    private int frameIndex = 0;
    private int currentFPS = 0;
    private int minFPS = 999;
    private int maxFPS = 0;
    private long lastFPSUpdate = 0;
    private int frameCount = 0;

    // GC optimization
    private long lastGCHint = 0;
    private static final long GC_INTERVAL_MS = 30_000; // Hint GC every 30s

    @Override
    public void onInitializeClient() {
        instance = this;

        // Tick handler for FPS tracking + GC optimization
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!enabled || client.player == null) return;

            // FPS calculation
            long now = System.currentTimeMillis();
            frameCount++;
            if (now - lastFPSUpdate >= 1000) {
                currentFPS = frameCount;
                if (currentFPS > 0 && currentFPS < minFPS) minFPS = currentFPS;
                if (currentFPS > maxFPS) maxFPS = currentFPS;
                frameCount = 0;
                lastFPSUpdate = now;
            }

            // GC hint — reduces random lag spikes
            if (now - lastGCHint > GC_INTERVAL_MS) {
                lastGCHint = now;
                // Suggest GC during low-activity moment
                long free = Runtime.getRuntime().freeMemory();
                long total = Runtime.getRuntime().totalMemory();
                double usedPercent = 1.0 - (double) free / total;
                if (usedPercent > 0.75) {
                    System.gc();
                }
            }
        });

        // Register FPS HUD
        try {
            HudElementRegistry.attachElementAfter(
                VanillaHudElements.CHAT,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("fpsboost", "fps_hud"),
                (GuiGraphicsExtractor gfx, DeltaTracker dt) -> {
                    if (!enabled || !showFPS) return;
                    renderFPSOverlay(gfx);
                }
            );
        } catch (Exception e) {
            System.err.println("[FPSBoost] Failed to register HUD: " + e.getMessage());
        }

        System.out.println("[FPSBoost] v1.0 loaded — entity cull, particle reduce, GC optimizer");
    }

    private void renderFPSOverlay(GuiGraphicsExtractor gfx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        var font = mc.font;
        int screenW = mc.getWindow().getGuiScaledWidth();

        // FPS color: green > 100, yellow 60-100, red < 60
        int color;
        if (currentFPS >= 100) color = 0xFF55FF55;
        else if (currentFPS >= 60) color = 0xFFFFFF55;
        else color = 0xFFFF5555;

        String fpsText = currentFPS + " FPS";
        String rangeText = "L:" + minFPS + " H:" + maxFPS;

        // Memory info
        long used = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576;
        long total = Runtime.getRuntime().totalMemory() / 1048576;
        String memText = used + "/" + total + "MB";

        int fpsW = font.width(fpsText);
        int rangeW = font.width(rangeText);
        int memW = font.width(memText);
        int maxW = Math.max(fpsW, Math.max(rangeW, memW));

        int x = screenW - maxW - 8;

        // Background
        gfx.fill(x - 3, 2, screenW - 2, 36, 0x88000000);

        // FPS
        gfx.text(font, fpsText, x, 4, color);
        // Range
        gfx.text(font, rangeText, x, 14, 0xFFAAAAAA);
        // Memory
        int memColor = used > total * 0.8 ? 0xFFFF5555 : 0xFFAAAAAA;
        gfx.text(font, memText, x, 24, memColor);
    }

    // === Called from mixins ===

    public boolean shouldRenderEntity(double distSq) {
        if (!enabled) return true;
        return distSq < entityRenderDistanceLimit * entityRenderDistanceLimit;
    }

    public boolean shouldSpawnParticle() {
        if (!enabled) return true;
        return Math.random() < particleMultiplier;
    }

    public boolean shouldReduceAnimations() {
        return enabled && reduceAnimations;
    }

    public boolean isEnabled() { return enabled; }
    public int getCurrentFPS() { return currentFPS; }
}
