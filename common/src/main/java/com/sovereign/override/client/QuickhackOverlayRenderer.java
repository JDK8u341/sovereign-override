package com.sovereign.override.client;

import com.sovereign.override.core.QuickhackProtocol;
import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.defense.ThreatIntelligence;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.List;

/**
 * Diegetic 3D-Projected Spatial Quickhack Overlay.
 * Zero 2D ClickGUI windows: projects the locked entity's live 3D coordinates into screen space
 * and draws a razor-clean leader-line straight to the floating Obsidian-Glass Reality Inspector & Combo Queue.
 */
public final class QuickhackOverlayRenderer {
    private static final Matrix4f CACHED_MODEL_VIEW = new Matrix4f();
    private static final Matrix4f CACHED_PROJECTION = new Matrix4f();
    private static Vec3 cachedCameraPos = Vec3.ZERO;

    private static final int BG_OBSIDIAN = 0xD80B0E14;
    private static final int BG_SELECTED = 0xEE152230;
    private static final int COL_WHITE = 0xFFF5F7FA;
    private static final int COL_MUTED = 0xFF8C9AB0;
    private static final int COL_CYAN = 0xFF38F2FF;
    private static final int COL_GOLD = 0xFFF4C86A;
    private static final int COL_CRIMSON = 0xFFFF2A4B;

    private QuickhackOverlayRenderer() {}

    public static void captureWorldMatrices(Matrix4f modelView, Matrix4f projection, Vec3 cameraPos) {
        CACHED_MODEL_VIEW.set(modelView);
        CACHED_PROJECTION.set(projection);
        cachedCameraPos = cameraPos;
    }

    public static void render(GuiGraphics g, float partialTick) {
        if (!QuickhackClientController.isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        Font font = mc.font;

        // Subtle cool bullet-time edge frame (100% Oculus / Veil compatible, zero eye-bleed)
        int edgeColor = 0x5538F2FF;
        g.fill(0, 0, sw, 1, edgeColor);
        g.fill(0, sh - 1, sw, sh, edgeColor);
        g.fill(0, 0, 1, sh, edgeColor);
        g.fill(sw - 1, 0, sw, sh, edgeColor);

        // Top-center minimalist bullet-time indicator
        String banner = "[ 现实骇入视界 // 0.05x 子弹时间 ]";
        int bw = font.width(banner);
        g.fill(sw / 2 - bw / 2 - 8, 8, sw / 2 + bw / 2 + 8, 20, 0xCC0B0E14);
        g.fill(sw / 2 - bw / 2 - 8, 20, sw / 2 + bw / 2 + 8, 21, COL_CYAN);
        g.drawString(font, banner, sw / 2 - bw / 2, 10, COL_CYAN, false);

        int lockedId = QuickhackClientController.getLockedEntityId();
        Entity target = lockedId >= 0 ? mc.level.getEntity(lockedId) : null;

        int anchorX = sw / 2 + 28;
        int anchorY = sh / 2 - 54;

        if (target != null && !target.isRemoved()) {
            Vec3 worldCenter = target.getBoundingBox().getCenter();
            float[] projected = projectToScreen(worldCenter, sw, sh);
            if (projected != null) {
                int tx = (int) projected[0];
                int ty = (int) projected[1];
                drawTargetDiamond(g, tx, ty, ThreatIntelligence.isAutoThreat(target, mc.player) ? COL_CRIMSON : COL_CYAN);

                // Position card cleanly beside the 3D target without going offscreen
                anchorX = tx + 34;
                if (anchorX + 188 > sw) {
                    anchorX = Math.max(10, tx - 210);
                }
                anchorY = Math.max(26, Math.min(sh - 165, ty - 42));

                // Clean orthogonal leader line connecting 3D target reticle to Reality Inspector card
                int midX = (tx < anchorX) ? anchorX - 10 : anchorX + 184;
                drawHorizontalLine(g, Math.min(tx, midX), Math.max(tx, midX), ty, COL_CYAN);
                drawVerticalLine(g, midX, Math.min(ty, anchorY + 12), Math.max(ty, anchorY + 12), COL_CYAN);
            }
            renderEntityInspectorAndStack(g, font, target, anchorX, anchorY);
        } else {
            // World / Self Directive spatial stack offset cleanly right of crosshair
            anchorX = sw / 2 + 26;
            anchorY = sh / 2 - 58;
            renderWorldDirectiveStack(g, font, anchorX, anchorY);
        }
    }

    private static void renderEntityInspectorAndStack(GuiGraphics g, Font font, Entity target, int x, int y) {
        int cardW = 182;
        ResourceLocation typeId = EntityType.getKey(target.getType());
        String modNs = typeId != null ? typeId.getNamespace() : "unknown";
        String entityName = target.getName().getString();
        if (entityName.length() > 22) {
            entityName = entityName.substring(0, 22) + "..";
        }

        float hp = (target instanceof LivingEntity le) ? le.getHealth() : 0.0F;
        float maxHp = (target instanceof LivingEntity le) ? le.getMaxHealth() : 0.0F;
        boolean invuln = target.isInvulnerable();
        boolean stripped = EntityControlRegistry.isStripped(target.getUUID());

        // Header: Live Reality Internals
        int headerH = 38;
        g.fill(x, y, x + cardW, y + headerH, BG_OBSIDIAN);
        g.fill(x, y, x + 2, y + headerH, COL_CRIMSON);
        g.fill(x, y + headerH - 1, x + cardW, y + headerH, 0x66FF2A4B);

        g.drawString(font, entityName, x + 6, y + 4, COL_WHITE, false);
        g.drawString(font, "来源:" + modNs + " | 生命:" + String.format("%.0f/%.0f", hp, maxHp), x + 6, y + 15, COL_MUTED, false);
        String flags = "无敌特权: " + (stripped ? "已剥离" : (invuln ? "开启" : "无"));
        g.drawString(font, flags, x + 6, y + 26, stripped ? COL_CYAN : (invuln ? COL_CRIMSON : COL_GOLD), false);

        // Protocol Stack
        QuickhackProtocol[] options = QuickhackProtocol.entityProtocols();
        int selected = QuickhackClientController.getSelectedIndex();
        int rowY = y + headerH + 2;
        int rowH = 14;
        for (int i = 0; i < options.length; i++) {
            QuickhackProtocol p = options[i];
            boolean isSel = (i == selected);
            int accent = p.isCrimson() ? COL_CRIMSON : COL_CYAN;
            g.fill(x, rowY, x + cardW, rowY + rowH, isSel ? BG_SELECTED : BG_OBSIDIAN);
            if (isSel) {
                g.fill(x, rowY, x + 3, rowY + rowH, accent);
                g.fill(x + cardW - 1, rowY, x + cardW, rowY + rowH, accent);
            }
            String label = (isSel ? "> " : "  ") + Component.translatable(p.translationKey()).getString();
            g.drawString(font, label, x + 5, rowY + 3, isSel ? COL_WHITE : COL_MUTED, false);
            rowY += rowH + 1;
        }

        // Queued Combo Chain bar
        List<QuickhackProtocol> queue = QuickhackClientController.getQueuedCombo();
        int footerY = rowY + 2;
        g.fill(x, footerY, x + cardW, footerY + 24, BG_OBSIDIAN);
        g.fill(x, footerY, x + cardW, footerY + 1, 0x6638F2FF);
        if (queue.isEmpty()) {
            g.drawString(font, "左键: 加入连招 | 滚轮: 切换协议", x + 5, footerY + 4, COL_MUTED, false);
            g.drawString(font, "松开左Alt: 依次引爆连招", x + 5, footerY + 14, COL_CYAN, false);
        } else {
            StringBuilder sb = new StringBuilder("连招队列 [" + queue.size() + "/4]: ");
            for (int i = 0; i < queue.size(); i++) {
                if (i > 0) sb.append(" > ");
                sb.append(i + 1);
            }
            g.drawString(font, sb.toString(), x + 5, footerY + 4, COL_GOLD, false);
            String lastTag = queue.get(queue.size() - 1).codeTag();
            g.drawString(font, "末尾: " + lastTag + " (右键撤回)", x + 5, footerY + 14, COL_WHITE, false);
        }
    }

    private static void renderWorldDirectiveStack(GuiGraphics g, Font font, int x, int y) {
        int cardW = 186;
        int headerH = 18;
        g.fill(x, y, x + cardW, y + headerH, BG_OBSIDIAN);
        g.fill(x, y, x + 2, y + headerH, COL_CYAN);
        g.drawString(font, "主权覆写 // 自身与现实指令", x + 6, y + 5, COL_CYAN, false);

        QuickhackProtocol[] options = QuickhackProtocol.worldDirectives();
        boolean submenuOpen = QuickhackClientController.isUnsealSubmenuOpen();
        int selected = QuickhackClientController.getSelectedIndex();
        int rowY = y + headerH + 2;
        int rowH = 15;
        int unsealRowY = rowY;
        for (int i = 0; i < options.length; i++) {
            QuickhackProtocol p = options[i];
            if (p == QuickhackProtocol.CLEAR_QUARANTINE) {
                unsealRowY = rowY;
            }
            boolean isSel = (i == selected);
            int accent = p.isCrimson() ? COL_CRIMSON : COL_CYAN;
            g.fill(x, rowY, x + cardW, rowY + rowH, (isSel && !submenuOpen) ? BG_SELECTED : BG_OBSIDIAN);
            if (isSel) {
                g.fill(x, rowY, x + 3, rowY + rowH, submenuOpen ? COL_GOLD : accent);
            }
            String stateSuffix = resolveSelfToggleState(p);
            String label = (isSel ? "> " : "  ") + Component.translatable(p.translationKey()).getString() + stateSuffix;
            g.drawString(font, label, x + 5, rowY + 3, isSel ? COL_WHITE : COL_MUTED, false);
            rowY += rowH + 1;
        }
        g.fill(x, rowY + 1, x + cardW, rowY + 14, BG_OBSIDIAN);
        g.drawString(font, submenuOpen ? "右键: 收起二级菜单" : "滚轮: 选择指令 | 左键: 执行/展开", x + 5, rowY + 4, COL_MUTED, false);

        // Collapsible Level-2 Granular Per-Species Unseal Submenu (opens cleanly to the right!)
        if (submenuOpen) {
            renderUnsealSubmenu(g, font, x + cardW + 8, unsealRowY - 18);
        }
    }

    private static void renderUnsealSubmenu(GuiGraphics g, Font font, int sx, int sy) {
        List<String> sealedTypes = SovereignClientState.getQuarantinedTypes();
        int subW = 166;
        int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        if (sx + subW > sw - 6) {
            sx = Math.max(6, sx - subW - 202);
        }
        sy = Math.max(24, sy);

        int subSel = QuickhackClientController.getSubmenuSelectedIndex();
        int headerH = 18;
        g.fill(sx, sy, sx + subW, sy + headerH, BG_OBSIDIAN);
        g.fill(sx, sy, sx + 2, sy + headerH, COL_GOLD);
        g.drawString(font, "二级菜单 // 按物种精准解封", sx + 6, sy + 5, COL_GOLD, false);

        int ry = sy + headerH + 2;
        int rh = 15;

        // Row 0: Unseal All
        boolean allSel = (subSel == 0);
        g.fill(sx, ry, sx + subW, ry + rh, allSel ? BG_SELECTED : BG_OBSIDIAN);
        if (allSel) {
            g.fill(sx, ry, sx + 3, ry + rh, COL_CYAN);
        }
        g.drawString(font, (allSel ? "> " : "  ") + "一键解除全部封印 (" + sealedTypes.size() + ")", sx + 5, ry + 3, allSel ? COL_CYAN : COL_WHITE, false);
        ry += rh + 1;

        // Rows 1..N: Individual sealed species
        for (int i = 0; i < sealedTypes.size(); i++) {
            boolean isSel = (subSel == i + 1);
            String fullId = sealedTypes.get(i);
            int colon = fullId.indexOf(':');
            String ns = colon >= 0 ? fullId.substring(0, colon) : "";
            String path = colon >= 0 ? fullId.substring(colon + 1) : fullId;
            String display = path + (ns.isEmpty() || "minecraft".equals(ns) ? "" : " (" + ns + ")");
            if (display.length() > 22) {
                display = display.substring(0, 22) + "..";
            }

            g.fill(sx, ry, sx + subW, ry + rh, isSel ? BG_SELECTED : BG_OBSIDIAN);
            if (isSel) {
                g.fill(sx, ry, sx + 3, ry + rh, COL_GOLD);
            }
            g.drawString(font, (isSel ? "> " : "  ") + display, sx + 5, ry + 3, isSel ? COL_GOLD : COL_MUTED, false);
            ry += rh + 1;
        }

        g.fill(sx, ry + 1, sx + subW, ry + 14, BG_OBSIDIAN);
        g.drawString(font, "左键: 解封此项 | 右键: 返回", sx + 5, ry + 4, COL_MUTED, false);
    }

    private static String resolveSelfToggleState(QuickhackProtocol p) {
        return switch (p) {
            case TOGGLE_PHASE_WALK -> SovereignClientState.isPhaseWalk() ? " [开]" : " [关]";
            case TOGGLE_SANDEVISTAN -> SovereignClientState.isSandevistanActive() ? " [开]" : " [关]";
            case TOGGLE_STEALTH_FLIGHT -> SovereignClientState.isStealthFlight() ? " [开]" : " [关]";
            case CLEAR_QUARANTINE -> {
                int n = SovereignClientState.getQuarantinedCount();
                yield n > 0 ? " [" + n + "] >" : " [空]";
            }
            default -> "";
        };
    }

    private static void drawTargetDiamond(GuiGraphics g, int cx, int cy, int col) {
        int r = 7;
        g.fill(cx - r, cy - 1, cx - r + 4, cy + 1, col);
        g.fill(cx + r - 4, cy - 1, cx + r, cy + 1, col);
        g.fill(cx - 1, cy - r, cx + 1, cy - r + 4, col);
        g.fill(cx - 1, cy + r - 4, cx + 1, cy + r, col);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, COL_WHITE);
    }

    private static void drawHorizontalLine(GuiGraphics g, int x0, int x1, int y, int col) {
        g.fill(x0, y, x1 + 1, y + 1, col);
    }

    private static void drawVerticalLine(GuiGraphics g, int x, int y0, int y1, int col) {
        g.fill(x, y0, x + 1, y1 + 1, col);
    }

    private static float[] projectToScreen(Vec3 worldPos, int screenW, int screenH) {
        Vector4f vec = new Vector4f(
                (float) (worldPos.x - cachedCameraPos.x),
                (float) (worldPos.y - cachedCameraPos.y),
                (float) (worldPos.z - cachedCameraPos.z),
                1.0F
        );
        vec.mul(CACHED_MODEL_VIEW);
        vec.mul(CACHED_PROJECTION);
        if (vec.w() <= 0.001F) {
            return null;
        }
        float ndcX = vec.x() / vec.w();
        float ndcY = vec.y() / vec.w();
        float sx = (ndcX * 0.5F + 0.5F) * screenW;
        float sy = (1.0F - (ndcY * 0.5F + 0.5F)) * screenH;
        return new float[]{sx, sy};
    }
}
