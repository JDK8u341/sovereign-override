package com.sovereign.override.client.vfx;

import com.sovereign.override.client.SovereignClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Renders:
 * 1) Last-Stand Emergency Banner ("[CRITICAL THREAT DETECTED // PRESS R TO REVOKE REALITY]")
 * 2) Jumpscare / Death-Screen Diagonal Slice & Geometric Glass Shatter ("[OVERRIDE // DENIED]")
 */
public final class ShatterOverlayRenderer {
    private static final int COL_OBSIDIAN = 0xDD0B0E14;
    private static final int COL_WHITE = 0xFFF5F7FA;
    private static final int COL_CYAN = 0xFF38F2FF;
    private static final int COL_CRIMSON = 0xFFFF2A4B;

    private ShatterOverlayRenderer() {}

    public static void render(GuiGraphics g, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        Font font = mc.font;
        long now = System.currentTimeMillis();

        // 1. Last-Stand Emergency Revoke Prompt (when lethal blow intercepted in Dormant mode)
        if (SovereignClientState.isLastStandActive()) {
            // Subtle crimson edge pulse
            float pulse = 0.55F + 0.45F * (float) Math.sin(now * 0.014);
            int borderAlpha = (int) (pulse * 190);
            int borderCol = (borderAlpha << 24) | (COL_CRIMSON & 0x00FFFFFF);
            g.fill(0, 0, sw, 3, borderCol);
            g.fill(0, sh - 3, sw, sh, borderCol);
            g.fill(0, 3, 3, sh - 3, borderCol);
            g.fill(sw - 3, 3, sw, sh - 3, borderCol);

            String title = "[ CRITICAL THREAT DETECTED // LETHAL STATE SUSPENDED ]";
            String sub = "PRESS [ R ] TO SHATTER DEATH & REVOKE REALITY";
            int boxW = Math.max(font.width(title), font.width(sub)) + 28;
            int bx = sw / 2 - boxW / 2;
            int by = (int) (sh * 0.64F);

            g.fill(bx, by, bx + boxW, by + 34, COL_OBSIDIAN);
            g.fill(bx, by, bx + boxW, by + 2, COL_CRIMSON);
            g.fill(bx, by + 32, bx + boxW, by + 34, COL_CYAN);
            g.drawCenteredString(font, title, sw / 2, by + 6, COL_CRIMSON);
            g.drawCenteredString(font, sub, sw / 2, by + 19, COL_WHITE);
        }

        // 2. Jumpscare / Death-Screen Diagonal Slice & Tumbling Geometric Shards!
        for (SovereignVfxManager.ShatterEffect effect : SovereignVfxManager.shatterEffects()) {
            long age = now - effect.startMs();
            float t = Math.min(1.0F, (float) age / effect.durationMs());
            int cx = sw / 2;
            int cy = sh / 2;

            if (age < 170L) {
                // Phase 1: Crisp freeze-stamp & diagonal laser cleave!
                int stampW = font.width(effect.stampText()) + 36;
                int stampH = 28;
                g.fill(cx - stampW / 2, cy - stampH / 2, cx + stampW / 2, cy + stampH / 2, 0xEE0B0E14);
                g.fill(cx - stampW / 2, cy - stampH / 2, cx + stampW / 2, cy - stampH / 2 + 2, COL_CRIMSON);
                g.fill(cx - stampW / 2, cy + stampH / 2 - 2, cx + stampW / 2, cy + stampH / 2, COL_CRIMSON);
                g.drawCenteredString(font, "[ " + effect.stampText() + " ]", cx, cy - 4, COL_CRIMSON);

                // Razor diagonal light-seam sweeping across the center
                float slashFrac = Math.min(1.0F, age / 140.0F);
                int steps = 28;
                for (int i = 0; i < (int) (steps * slashFrac); i++) {
                    float f = (float) i / steps - 0.5F;
                    int px = (int) (cx + f * sw * 0.58F);
                    int py = (int) (cy - f * sh * 0.42F);
                    g.fill(px - 6, py - 2, px + 6, py + 2, COL_WHITE);
                    g.fill(px - 9, py - 1, px + 9, py + 1, 0xAA38F2FF);
                }
            } else {
                // Phase 2: 18 tumbling geometric glass shards flying outward!
                float st = Math.min(1.0F, (float) (age - 170L) / (effect.durationMs() - 170L));
                float alpha = Math.max(0.0F, 1.0F - st);
                int aBg = (int) (alpha * 210);
                int aEdge = (int) (alpha * 255);

                for (int i = 0; i < 18; i++) {
                    double ang = (i / 18.0) * Math.PI * 2.0 + (i % 3) * 0.14;
                    double speed = 55.0 + (i % 5) * 34.0;
                    int sx = (int) (cx + Math.cos(ang) * speed * st * (1.2 + st));
                    int sy = (int) (cy + Math.sin(ang) * speed * st * (1.1 + st) + st * st * 48.0);
                    int rw = 10 + (i % 4) * 7;
                    int rh = 6 + ((i + 1) % 3) * 5;

                    int edgeCol = (i % 3 == 0) ? ((aEdge << 24) | (COL_CRIMSON & 0x00FFFFFF))
                            : ((aEdge << 24) | (COL_CYAN & 0x00FFFFFF));
                    g.fill(sx - rw / 2, sy - rh / 2, sx + rw / 2, sy + rh / 2, (aBg << 24) | 0x0B0E14);
                    g.fill(sx - rw / 2, sy - rh / 2, sx + rw / 2, sy - rh / 2 + 1, edgeCol);
                    g.fill(sx - rw / 2, sy + rh / 2 - 1, sx + rw / 2, sy + rh / 2, edgeCol);
                }
            }
        }
    }
}
