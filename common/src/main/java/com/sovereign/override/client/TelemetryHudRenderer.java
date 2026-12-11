package com.sovereign.override.client;

import com.sovereign.override.config.SovereignConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

/**
 * Restrained Digital Divinity Telemetry HUD.
 * - Zero visual clutter while Dormant
 * - Pure standard GuiGraphics pass (100% safe with Sodium/Embeddium, Iris/Oculus, and Veil)
 * - Strict 3-color discipline: Obsidian Glass + Pure White + Astral Cyan/Gold + Surgical Crimson
 */
public final class TelemetryHudRenderer {
    private static final int COLOR_OBSIDIAN_BG = 0xCC0B0E14;
    private static final int COLOR_PURE_WHITE = 0xFFF5F7FA;
    private static final int COLOR_MUTED_TEXT = 0xFFAAB4C4;
    private static final int COLOR_ASTRAL_CYAN = 0xFF38F2FF;
    private static final int COLOR_SOVEREIGN_GOLD = 0xFFF4C86A;
    private static final int COLOR_CRIMSON_ALERT = 0xFFFF2A4B;

    private TelemetryHudRenderer() {}

    public static void render(GuiGraphics graphics, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        Font font = mc.font;

        int accentColor = resolvePrimaryAccent();

        // 1. Brief 0.3s surgical crimson hairline border flash when blocking a malicious call
        float flash = SovereignClientState.getCrimsonFlashAlpha();
        if (flash > 0.01F) {
            int alpha = (int) (flash * 140.0F);
            int borderCol = (alpha << 24) | (COLOR_CRIMSON_ALERT & 0x00FFFFFF);
            graphics.fill(0, 0, screenW, 2, borderCol);
            graphics.fill(0, screenH - 2, screenW, screenH, borderCol);
            graphics.fill(0, 2, 2, screenH - 2, borderCol);
            graphics.fill(screenW - 2, 2, screenW, screenH - 2, borderCol);
        }

        int cursorY = 12;

        // 2. Minimal Sovereign Status Ribbon (top-right, ONLY visible while Ascended)
        if (SovereignClientState.isAscended()) {
            String header = "SOVEREIGN // ROOT ACTIVE";
            int textW = font.width(header);
            int boxW = Math.max(textW + 16, 148);
            int x1 = screenW - 10;
            int x0 = x1 - boxW;
            int boxH = 22;

            graphics.fill(x0, cursorY, x1, cursorY + boxH, COLOR_OBSIDIAN_BG);
            graphics.fill(x1 - 2, cursorY, x1, cursorY + boxH, accentColor);
            graphics.drawString(font, header, x0 + 7, cursorY + 4, COLOR_PURE_WHITE, false);

            // Thin override charge bar
            float chargeRatio = Math.max(0.0F, Math.min(1.0F, SovereignClientState.getOverrideCharge() / 100.0F));
            int barX0 = x0 + 7;
            int barX1 = x1 - 7;
            int barY = cursorY + 16;
            graphics.fill(barX0, barY, barX1, barY + 2, 0x44FFFFFF);
            int fillW = (int) ((barX1 - barX0) * chargeRatio);
            if (fillW > 0) {
                graphics.fill(barX0, barY, barX0 + fillW, barY + 2, accentColor);
            }

            cursorY += boxH + 6;
        }

        // 3. Telemetry Intercept Toasts (always visible when an intercept or protocol occurs)
        if (!SovereignConfig.client().showTelemetryToasts) {
            return;
        }
        List<SovereignClientState.TelemetryToast> toasts = SovereignClientState.snapshotActiveToasts();
        long now = System.currentTimeMillis();
        for (SovereignClientState.TelemetryToast toast : toasts) {
            long age = now - toast.createdMs();
            float fade = age > 3200L ? Math.max(0.0F, 1.0F - (age - 3200L) / 600.0F) : 1.0F;
            if (fade <= 0.02F) {
                continue;
            }

            String badge = "[" + toast.type().badge() + "]";
            String detail = toast.count() > 1 ? toast.detail() + " (x" + toast.count() + ")" : toast.detail();
            int lineW = Math.max(font.width(badge), font.width(detail)) + 16;
            int x1 = screenW - 10;
            int x0 = x1 - lineW;
            int cardH = 24;

            int stripColor = toast.type().isCrimsonAlert() ? COLOR_CRIMSON_ALERT : accentColor;
            int bgAlpha = (int) (0xCC * fade);
            int fgAlpha = (int) (0xFF * fade);

            graphics.fill(x0, cursorY, x1, cursorY + cardH, (bgAlpha << 24) | (COLOR_OBSIDIAN_BG & 0x00FFFFFF));
            graphics.fill(x1 - 2, cursorY, x1, cursorY + cardH, (fgAlpha << 24) | (stripColor & 0x00FFFFFF));
            graphics.drawString(font, badge, x0 + 6, cursorY + 3, (fgAlpha << 24) | (stripColor & 0x00FFFFFF), false);
            graphics.drawString(font, detail, x0 + 6, cursorY + 13, (fgAlpha << 24) | (COLOR_MUTED_TEXT & 0x00FFFFFF), false);

            cursorY += cardH + 4;
        }
    }

    private static int resolvePrimaryAccent() {
        String preset = SovereignConfig.client().themePreset;
        if ("DUAL_GOLD_CRIMSON".equalsIgnoreCase(preset) || "PURE_DIVINE_GOLD".equalsIgnoreCase(preset)) {
            return COLOR_SOVEREIGN_GOLD;
        }
        if ("BLACKWALL_CRIMSON".equalsIgnoreCase(preset)) {
            return COLOR_CRIMSON_ALERT;
        }
        return COLOR_ASTRAL_CYAN;
    }
}
