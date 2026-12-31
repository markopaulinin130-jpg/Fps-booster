package com.fpsboost;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * FPS Boost v4.0 ULTRA — Maximum performance for mobile/Zalith
 * NO MIXINS — pure settings + aggressive auto-tune
 */
public class FPSBoostMod implements ClientModInitializer {

    private static FPSBoostMod instance;

    // Use MC's own FPS counter
    private int currentFPS = 0;

    // Auto-tuning
    private int originalRenderDistance = -1;
    private int currentRenderDistance = -1;
    private boolean autoTuningActive = false;
    private long lastTuneCheck = 0;
    private static final long TUNE_INTERVAL_MS = 2000;
    private static final int TARGET_FPS = 60;
    private static final int RECOVER_FPS = 100;
    private static final int MIN_RENDER_DISTANCE = 3;

    // GC
    private long lastGCHint = 0;
    private boolean settingsApplied = false;
    private int tickCount = 0;

    @Override
    public void onInitializeClient() {
        instance = this;

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            long now = System.currentTimeMillis();
            tickCount++;

            // Read MC's real FPS counter via reflection
            try {
                currentFPS = Minecraft.getInstance().getFps();
            } catch (Exception e) {
                // fallback — try field access
                try {
                    var f = Minecraft.class.getDeclaredField("fps");
                    f.setAccessible(true);
                    currentFPS = f.getInt(null);
                } catch (Exception ignored) {}
            }

            // One-time ULTRA settings
            if (!settingsApplied) {
                applyUltraSettings(client);
                settingsApplied = true;
            }

            // Aggressive auto-tune every 2s
            if (now - lastTuneCheck > TUNE_INTERVAL_MS && currentFPS > 0) {
                lastTuneCheck = now;
                autoTune(client);
            }

            // GC every 15s if memory > 60%
            if (now - lastGCHint > 15_000) {
                lastGCHint = now;
                long free = Runtime.getRuntime().freeMemory();
                long total = Runtime.getRuntime().totalMemory();
                if ((1.0 - (double) free / total) > 0.60) {
                    System.gc();
                }
            }
        });

        // FPS HUD
        try {
            net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementAfter(
                net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("fpsboost", "fps_hud"),
                (GuiGraphicsExtractor gfx, DeltaTracker dt) -> renderHUD(gfx)
            );
        } catch (Exception e) {
            System.err.println("[FPSBoost] HUD failed: " + e.getMessage());
        }

        System.out.println("[FPSBoost] v4.0 ULTRA loaded");
    }

    private void applyUltraSettings(Minecraft mc) {
        var opts = mc.options;

        // Save original RD
        try {
            originalRenderDistance = opts.renderDistance().get();
            // Immediately cap render distance to 8 max for mobile
            currentRenderDistance = Math.min(originalRenderDistance, 8);
            opts.renderDistance().set(currentRenderDistance);
        } catch (Exception e) {}

        // Simulation distance — lower = less entity processing
        try { opts.simulationDistance().set(5); } catch (Exception e) {}

        // Max framerate unlimited
        try { opts.framerateLimit().set(260); } catch (Exception e) {}

        // Particles MINIMAL via reflection
        try {
            var particleOpt = opts.particles();
            Object current = particleOpt.get();
            Class<?> enumClass = current.getClass();
            if (enumClass.isEnum()) {
                Object[] constants = enumClass.getEnumConstants();
                if (constants.length >= 3) {
                    @SuppressWarnings("unchecked")
                    var typedOpt = (net.minecraft.client.OptionInstance<Object>) (Object) particleOpt;
                    typedOpt.set(constants[constants.length - 1]); // MINIMAL
                }
            }
        } catch (Exception e) {}

        // Graphics FAST — try multiple method names since it varies by MC version
        try {
            java.lang.reflect.Method m = null;
            for (String name : new String[]{"graphicsMode", "graphicsLevel", "renderType"}) {
                try { m = opts.getClass().getMethod(name); break; } catch (NoSuchMethodException ignored) {}
            }
            if (m != null) {
                Object graphicsOpt = m.invoke(opts);
                var getMethod = graphicsOpt.getClass().getMethod("get");
                Object current = getMethod.invoke(graphicsOpt);
                Class<?> enumClass = current.getClass();
                if (enumClass.isEnum()) {
                    Object[] constants = enumClass.getEnumConstants();
                    if (constants.length >= 1) {
                        var setMethod = graphicsOpt.getClass().getMethod("set", Object.class);
                        setMethod.invoke(graphicsOpt, constants[0]); // FAST is first
                    }
                }
            }
        } catch (Exception e) {}

        try { opts.enableVsync().set(false); } catch (Exception e) {}
        try { opts.ambientOcclusion().set(false); } catch (Exception e) {}
        try { opts.entityShadows().set(false); } catch (Exception e) {}
        try { opts.bobView().set(false); } catch (Exception e) {}
        try { opts.cloudStatus().set(net.minecraft.client.CloudStatus.OFF); } catch (Exception e) {}
        try { opts.entityDistanceScaling().set(0.5); } catch (Exception e) {}
        try { opts.fovEffectScale().set(0.0); } catch (Exception e) {}
        try { opts.screenEffectScale().set(0.0); } catch (Exception e) {}

        // Biome blend — lower = faster chunk rendering
        try { opts.biomeBlendRadius().set(0); } catch (Exception e) {}

        // GUI scale — smaller = less rendering
        try { opts.guiScale().set(2); } catch (Exception e) {}

        System.out.println("[FPSBoost] ULTRA settings applied — RD:" + currentRenderDistance);
    }

    private void autoTune(Minecraft mc) {
        try {
            var opts = mc.options;

            if (currentFPS < TARGET_FPS && currentRenderDistance > MIN_RENDER_DISTANCE) {
                // Drop FAST — 2 chunks at a time when very low
                int drop = currentFPS < 30 ? 2 : 1;
                currentRenderDistance = Math.max(MIN_RENDER_DISTANCE, currentRenderDistance - drop);
                opts.renderDistance().set(currentRenderDistance);
                autoTuningActive = true;
            } else if (currentFPS > RECOVER_FPS && currentRenderDistance < Math.min(originalRenderDistance, 10)) {
                // Recover slowly — only up to 10 max
                currentRenderDistance++;
                opts.renderDistance().set(currentRenderDistance);
            }
        } catch (Exception e) {}
    }

    private void renderHUD(GuiGraphicsExtractor gfx) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            var font = mc.font;
            int screenW = mc.getWindow().getGuiScaledWidth();

            int color;
            if (currentFPS >= 100) color = 0xFF55FF55;
            else if (currentFPS >= 60) color = 0xFFFFFF55;
            else if (currentFPS >= 30) color = 0xFFFFAA00;
            else color = 0xFFFF5555;

            String fpsText = currentFPS + " FPS";
            String rdText = "RD:" + currentRenderDistance;
            if (autoTuningActive && currentRenderDistance < originalRenderDistance) {
                rdText += " (auto)";
            }

            long usedMB = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576;
            long totalMB = Runtime.getRuntime().totalMemory() / 1048576;
            String memText = usedMB + "/" + totalMB + "MB";

            int maxW = Math.max(font.width(fpsText), Math.max(font.width(rdText), font.width(memText)));
            int x = screenW - maxW - 6;

            gfx.fill(x - 3, 2, screenW - 2, 36, 0x88000000);
            gfx.text(font, fpsText, x, 4, color);
            gfx.text(font, rdText, x, 14, autoTuningActive ? 0xFFFFAA00 : 0xFFAAAAAA);
            gfx.text(font, memText, x, 24, usedMB > totalMB * 0.8 ? 0xFFFF5555 : 0xFFAAAAAA);
        } catch (Exception e) {}
    }
}
