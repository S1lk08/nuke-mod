package com.nukemod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * Renders a full-screen white flash that snaps in instantly and fades out
 * over a couple of seconds, like a real nuclear flashbang.
 */
public class FlashOverlay {
    private static long flashStartTime = -1;
    private static float peakIntensity = 0f;
    private static final long FADE_DURATION_MS = 2200;

    public static void trigger(float intensity) {
        flashStartTime = System.currentTimeMillis();
        peakIntensity = Math.min(1.0f, intensity);
    }

    public static void render(DrawContext context) {
        if (flashStartTime < 0) return;

        long elapsed = System.currentTimeMillis() - flashStartTime;
        if (elapsed > FADE_DURATION_MS) {
            flashStartTime = -1;
            return;
        }

        float progress = elapsed / (float) FADE_DURATION_MS;
        // quick attack, slow fade: ease-out
        float alpha = peakIntensity * (1.0f - progress) * (1.0f - progress);

        MinecraftClient client = MinecraftClient.getInstance();
        int width = client.getWindow().getScaledWidth();
        int height = client.getWindow().getScaledHeight();

        int argb = ((int) (alpha * 255) << 24) | 0xFFFFFF;
        context.fill(0, 0, width, height, argb);
    }
}
