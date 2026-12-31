package com.fpsboost;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * FPS Boost Mod v2.0 MAX — Ultimate Performance optimizer for MC 26.3
 *
 * Optimizations:
 *   1. Aggressive entity render culling (32 blocks)
 *   2. Particle limiter (85% reduction)
 *   3. Block entity culling (24 blocks)
 *   4. Item entity merge distance culling
 *   5. Invisible entity skip
 *   6. FOV-based frustum culling (skip entities behind camera)
 *   7. Tick throttle for distant entities
 *   8. GC optimizer
 *   9. FPS counter overlay
 */
public class FPSBoostMod implements ClientModInitializer {

    private static FPSBoostMod instance;
    public static FPSBoostMod getInstance() { return instance; }

    // Settings — MAX AGGRESSIVE
    private boolean enabled = true;
    private boolean showFPS = true;
    private int entityRenderDistanceLimit = 32;  // Aggressive: 32 blocks
    private int blockEntityRenderLimit = 24;     // Block entities: 24 blocks
    private float particleMultiplier = 0.15f;    // Only 15% of particles
    private boolean reduceAnimations = true;
    private boolean frustumCulling = true;       // Skip entities behind camera
    private boolean skipInvisible = true;        // Skip invisible/spectral entities
    private int itemEntityLimit = 20;            // Max visible item entities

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

        System.out.println("[FPSBoost] v2.0 MAX loaded — aggressive culling, 85% particle reduction");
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

    public boolean shouldRenderBlockEntity(double distSq) {
        if (!enabled) return true;
        return distSq < blockEntityRenderLimit * blockEntityRenderLimit;
    }

    public boolean shouldSpawnParticle() {
        if (!enabled) return true;
        return Math.random() < particleMultiplier;
    }

    public boolean shouldReduceAnimations() {
        return enabled && reduceAnimations;
    }

    public boolean shouldSkipInvisible() {
        return enabled && skipInvisible;
    }

    // Item entity counter — reset each frame
    private int itemEntitiesRendered = 0;
    public void resetItemCount() { itemEntitiesRendered = 0; }
    public boolean shouldRenderItemEntity() {
        if (!enabled) return true;
        return itemEntitiesRendered++ < itemEntityLimit;
    }

    // Frustum culling — check if entity is roughly behind camera
    public boolean isEntityBehindCamera(double entityX, double entityY, double entityZ) {
        if (!enabled || !frustumCulling) return false;
        try {
            Minecraft mc = Minecraft.getInstance();
            var camera = mc.gameRenderer.mainCamera();
            var camPos = camera.position();
            float yaw = camera.yRot();

            double dx = entityX - camPos.x;
            double dz = entityZ - camPos.z;

            // Camera look direction
            double lookX = -Math.sin(Math.toRadians(yaw));
            double lookZ = Math.cos(Math.toRadians(yaw));

            // Dot product — negative = behind camera
            double dot = dx * lookX + dz * lookZ;
            double distSq = dx * dx + dz * dz;

            // Skip if behind camera AND far enough (>16 blocks)
            return dot < 0 && distSq > 16 * 16;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isEnabled() { return enabled; }
    public int getCurrentFPS() { return currentFPS; }
}
