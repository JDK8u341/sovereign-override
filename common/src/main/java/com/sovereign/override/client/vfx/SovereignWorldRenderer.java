package com.sovereign.override.client.vfx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.sovereign.override.client.QuickhackClientController;
import com.sovereign.override.client.QuickhackOverlayRenderer;
import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.config.SovereignConfig;
import com.sovereign.override.defense.ThreatIntelligence;
import com.sovereign.override.orbital.SmartOrbitalLanceEngine;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;

/**
 * High-Craft Digital Divinity 3D World Renderer.
 * - Zero FBO hijacking: uses pure RenderSystem + PositionColor lines/quads.
 * - 100% compatible with Sodium/Embeddium, Iris/Oculus, Veil (Backrooms), ImmediatelyFast, and RenderScale.
 * - ThreatESP iterates ClientLevel.entitiesForRendering() directly to bypass EntityCulling cleanly!
 */
public final class SovereignWorldRenderer {
    private SovereignWorldRenderer() {}

    public static void renderWorldEffects(PoseStack poseStack, Matrix4f projectionMatrix, Camera camera, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        Vec3 camPos = camera.getPosition();
        QuickhackOverlayRenderer.captureWorldMatrices(poseStack.last().pose(), projectionMatrix, camPos);
        SovereignVfxManager.pruneExpired();

        long now = System.currentTimeMillis();
        float[] primaryRgb = resolvePrimaryRgb();

        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);
        Matrix4f mat = poseStack.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();

        // --- PASS 1: Depth-Tested Crisp 3D World Geometry (Scan Waves, Slashes, Blink Rings, Orbital Beams, Executions) ---
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.lineWidth(2.2F);

        buf.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        renderScanWaves(buf, mat, now, primaryRgb);
        renderShockwaves(buf, mat, now, primaryRgb);
        renderBlinkTrails(buf, mat, now, primaryRgb);
        renderSlashArcs(buf, mat, now, primaryRgb);
        renderExecutionCollapses(buf, mat, now);
        renderOrbitalBeamLines(buf, mat, now, primaryRgb);
        tess.end();

        // --- PASS 2: Translucent Luminous Core Ribbons for Smart Orbital Beams & Slash Blades ---
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        renderOrbitalBeamCores(buf, mat, camPos, now, primaryRgb);
        renderSlashBladeRibbons(buf, mat, now, primaryRgb);
        tess.end();

        // --- PASS 3: Through-Wall ThreatESP 3D Corner Brackets (bypasses EntityCulling!) ---
        if (SovereignClientState.isAscended() || QuickhackClientController.isActive() || !SovereignVfxManager.scanWaves().isEmpty()) {
            RenderSystem.disableDepthTest();
            RenderSystem.lineWidth(2.0F);
            buf.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
            renderThreatCornerBrackets(buf, mat, mc, partialTick, primaryRgb);
            tess.end();
        }

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static void renderThreatCornerBrackets(BufferBuilder buf, Matrix4f mat, Minecraft mc, float partialTick, float[] primaryRgb) {
        int lockedId = QuickhackClientController.getLockedEntityId();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || !e.isAlive()) {
                continue;
            }
            boolean isLocked = (e.getId() == lockedId);
            if (!isLocked && !ThreatIntelligence.isAutoThreat(e, mc.player)) {
                continue;
            }
            if (e.distanceToSqr(mc.player) > 72.0 * 72.0) {
                continue;
            }

            double ix = e.xo + (e.getX() - e.xo) * partialTick;
            double iy = e.yo + (e.getY() - e.yo) * partialTick;
            double iz = e.zo + (e.getZ() - e.zo) * partialTick;
            AABB box = e.getBoundingBox().move(ix - e.getX(), iy - e.getY(), iz - e.getZ()).inflate(0.12);

            float r = isLocked ? 0.96F : 1.0F;
            float g = isLocked ? 0.97F : 0.16F;
            float b = isLocked ? 0.98F : 0.29F;
            float a = isLocked ? 1.0F : 0.85F;

            drawCornerBrackets(buf, mat, box, r, g, b, a);
            if (isLocked) {
                // Floating orbital lock ring around locked target
                drawHorizontalCircle(buf, mat, box.getCenter().x, box.maxY + 0.35, box.getCenter().z,
                        Math.max(0.65, e.getBbWidth() * 0.9), 20, primaryRgb[0], primaryRgb[1], primaryRgb[2], 0.95F);
            }
        }
    }

    private static void renderScanWaves(BufferBuilder buf, Matrix4f mat, long now, float[] primaryRgb) {
        for (SovereignVfxManager.ScanWave wave : SovereignVfxManager.scanWaves()) {
            float progress = Math.min(1.0F, (float) (now - wave.startMs()) / wave.durationMs());
            float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
            float radius = wave.isRollback() ? wave.maxRadius() * (1.0F - eased) : wave.maxRadius() * eased;
            float alpha = Math.max(0.0F, 1.0F - progress * 0.95F);

            float r = wave.isRollback() ? 0.96F : primaryRgb[0];
            float g = wave.isRollback() ? 0.78F : primaryRgb[1];
            float b = wave.isRollback() ? 0.42F : primaryRgb[2];

            // Crisp architectural geodesic sphere: 3 latitude rings + 2 orthogonal meridians
            drawHorizontalCircle(buf, mat, wave.center().x, wave.center().y, wave.center().z, radius, 48, 0.96F, 0.97F, 0.98F, alpha);
            drawHorizontalCircle(buf, mat, wave.center().x, wave.center().y + radius * 0.45, wave.center().z, radius * 0.89, 36, r, g, b, alpha * 0.75F);
            drawHorizontalCircle(buf, mat, wave.center().x, wave.center().y - radius * 0.45, wave.center().z, radius * 0.89, 36, r, g, b, alpha * 0.75F);
            drawVerticalCircle(buf, mat, wave.center(), radius, 0.0, 40, r, g, b, alpha * 0.55F);
            drawVerticalCircle(buf, mat, wave.center(), radius, Math.PI * 0.5, 40, r, g, b, alpha * 0.55F);
        }
    }

    private static void renderShockwaves(BufferBuilder buf, Matrix4f mat, long now, float[] primaryRgb) {
        for (SovereignVfxManager.ShockwaveRing ring : SovereignVfxManager.shockwaves()) {
            float t = Math.min(1.0F, (float) (now - ring.startMs()) / ring.durationMs());
            float eased = 1.0F - (1.0F - t) * (1.0F - t);
            float radius = ring.maxRadius() * eased;
            float alpha = 1.0F - t;
            float r = ring.crimson() ? 1.0F : primaryRgb[0];
            float g = ring.crimson() ? 0.16F : primaryRgb[1];
            float b = ring.crimson() ? 0.29F : primaryRgb[2];

            drawHorizontalCircle(buf, mat, ring.center().x, ring.center().y, ring.center().z, radius, 36, r, g, b, alpha);
            drawHorizontalCircle(buf, mat, ring.center().x, ring.center().y + 0.15, ring.center().z, radius * 0.82, 32, 0.96F, 0.97F, 0.98F, alpha * 0.7F);
        }
    }

    private static void renderBlinkTrails(BufferBuilder buf, Matrix4f mat, long now, float[] primaryRgb) {
        for (SovereignVfxManager.BlinkTrail trail : SovereignVfxManager.blinkTrails()) {
            float t = Math.min(1.0F, (float) (now - trail.startMs()) / trail.durationMs());
            float alpha = 1.0F - t;
            float r = trail.crimson() ? 1.0F : primaryRgb[0];
            float g = trail.crimson() ? 0.16F : primaryRgb[1];
            float b = trail.crimson() ? 0.29F : primaryRgb[2];

            addLine(buf, mat, trail.start(), trail.end(), 0.96F, 0.97F, 0.98F, alpha);
            Vec3 axis = trail.end().subtract(trail.start());
            if (axis.lengthSqr() > 0.2) {
                Vec3 dir = axis.normalize();
                int ringCount = 6;
                for (int i = 1; i <= ringCount; i++) {
                    Vec3 p = trail.start().lerp(trail.end(), (double) i / (ringCount + 1));
                    drawOrientedCircle(buf, mat, p, dir, 0.55 + t * 0.35, 12, r, g, b, alpha * 0.85F);
                }
            }
        }
    }

    private static void renderSlashArcs(BufferBuilder buf, Matrix4f mat, long now, float[] primaryRgb) {
        for (SovereignVfxManager.SlashArc arc : SovereignVfxManager.slashArcs()) {
            float t = Math.min(1.0F, (float) (now - arc.startMs()) / arc.durationMs());
            float alpha = 1.0F - t;
            Vec3 fwd = arc.lookDir().normalize();
            Vec3 up = Math.abs(fwd.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 right = fwd.cross(up).normalize();
            Vec3 orthoUp = right.cross(fwd).normalize();

            double tilt = switch (arc.comboStep()) {
                case 0 -> 0.55;
                case 1 -> -0.55;
                default -> 0.0;
            };
            Vec3 planeX = right.scale(Math.cos(tilt)).add(orthoUp.scale(Math.sin(tilt))).normalize();
            Vec3 planeY = fwd;

            float r = arc.comboStep() == 2 ? 1.0F : primaryRgb[0];
            float g = arc.comboStep() == 2 ? 0.16F : primaryRgb[1];
            float b = arc.comboStep() == 2 ? 0.29F : primaryRgb[2];

            int segs = 18;
            double radius = arc.scale() * (0.85 + t * 0.25);
            Vec3 prev = null;
            for (int i = 0; i <= segs; i++) {
                double ang = -1.25 + (2.5 * i / segs);
                Vec3 pt = arc.origin().add(planeX.scale(Math.sin(ang) * radius)).add(planeY.scale(Math.cos(ang) * radius * 0.65));
                if (prev != null) {
                    addLine(buf, mat, prev, pt, 0.98F, 0.99F, 1.0F, alpha);
                    addLine(buf, mat, prev.add(0, 0.08, 0), pt.add(0, 0.08, 0), r, g, b, alpha * 0.85F);
                }
                prev = pt;
            }
        }
    }

    private static void renderSlashBladeRibbons(BufferBuilder buf, Matrix4f mat, long now, float[] primaryRgb) {
        for (SovereignVfxManager.SlashArc arc : SovereignVfxManager.slashArcs()) {
            float t = Math.min(1.0F, (float) (now - arc.startMs()) / arc.durationMs());
            float alpha = (1.0F - t) * 0.55F;
            Vec3 fwd = arc.lookDir().normalize();
            Vec3 up = Math.abs(fwd.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 right = fwd.cross(up).normalize();
            Vec3 orthoUp = right.cross(fwd).normalize();

            double tilt = arc.comboStep() == 0 ? 0.55 : (arc.comboStep() == 1 ? -0.55 : 0.0);
            Vec3 planeX = right.scale(Math.cos(tilt)).add(orthoUp.scale(Math.sin(tilt))).normalize();
            Vec3 planeY = fwd;

            float r = arc.comboStep() == 2 ? 1.0F : primaryRgb[0];
            float g = arc.comboStep() == 2 ? 0.16F : primaryRgb[1];
            float b = arc.comboStep() == 2 ? 0.29F : primaryRgb[2];

            int segs = 16;
            double outerR = arc.scale() * (0.85 + t * 0.25);
            double innerR = outerR * 0.62;
            for (int i = 0; i < segs; i++) {
                double a0 = -1.25 + (2.5 * i / segs);
                double a1 = -1.25 + (2.5 * (i + 1) / segs);
                Vec3 o0 = arc.origin().add(planeX.scale(Math.sin(a0) * outerR)).add(planeY.scale(Math.cos(a0) * outerR * 0.65));
                Vec3 o1 = arc.origin().add(planeX.scale(Math.sin(a1) * outerR)).add(planeY.scale(Math.cos(a1) * outerR * 0.65));
                Vec3 i0 = arc.origin().add(planeX.scale(Math.sin(a0) * innerR)).add(planeY.scale(Math.cos(a0) * innerR * 0.65));
                Vec3 i1 = arc.origin().add(planeX.scale(Math.sin(a1) * innerR)).add(planeY.scale(Math.cos(a1) * innerR * 0.65));

                buf.vertex(mat, (float) o0.x, (float) o0.y, (float) o0.z).color(0.98F, 0.99F, 1.0F, alpha).endVertex();
                buf.vertex(mat, (float) o1.x, (float) o1.y, (float) o1.z).color(0.98F, 0.99F, 1.0F, alpha).endVertex();
                buf.vertex(mat, (float) i1.x, (float) i1.y, (float) i1.z).color(r, g, b, 0.0F).endVertex();
                buf.vertex(mat, (float) i0.x, (float) i0.y, (float) i0.z).color(r, g, b, 0.0F).endVertex();
            }
        }
    }

    private static void renderExecutionCollapses(BufferBuilder buf, Matrix4f mat, long now) {
        for (SovereignVfxManager.ExecutionCollapse ex : SovereignVfxManager.executions()) {
            float t = Math.min(1.0F, (float) (now - ex.startMs()) / ex.durationMs());
            float alpha = 1.0F - t;
            double rot = t * Math.PI * 3.5;

            // Phase 1 (0..0.45): Shrinking crimson-white wireframe octahedron cage
            if (t < 0.5F) {
                float cageScale = (1.0F - t * 1.8F) * Math.max(0.9F, ex.height() * 0.85F);
                drawOctahedron(buf, mat, ex.center(), Math.max(0.08, cageScale), rot, 1.0F, 0.16F, 0.29F, alpha);
                drawOctahedron(buf, mat, ex.center(), Math.max(0.05, cageScale * 0.65), -rot * 1.4, 0.96F, 0.97F, 0.98F, alpha);
            }

            // Phase 2: 24 crisp rising wireframe voxel shards dispersing upward into void!
            for (int i = 0; i < 24; i++) {
                double seed = i * 1.6180339;
                double ang = seed * 6.283 + t * 2.2;
                double radial = (0.3 + (i % 5) * 0.24) * (0.4 + t * 2.4);
                double lift = ((i % 7) * 0.25 - 0.5) + t * (1.8 + (i % 4) * 0.55);
                Vec3 shardPos = ex.center().add(Math.cos(ang) * radial, lift, Math.sin(ang) * radial);
                double s = 0.09 * (1.0 - t * 0.6);
                AABB voxel = new AABB(shardPos.x - s, shardPos.y - s, shardPos.z - s,
                        shardPos.x + s, shardPos.y + s, shardPos.z + s);
                boolean red = (i % 3 == 0);
                drawWireBox(buf, mat, voxel, red ? 1.0F : 0.96F, red ? 0.16F : 0.97F, red ? 0.29F : 0.98F, alpha);
            }
        }
    }

    private static void renderOrbitalBeamLines(BufferBuilder buf, Matrix4f mat, long now, float[] primaryRgb) {
        for (SovereignVfxManager.OrbitalBeamVisual beam : SovereignVfxManager.orbitalBeams()) {
            if (beam.spine.size() < 2) {
                continue;
            }
            long age = now - beam.startMs;
            float fade = age > (beam.descentMs + beam.prismBloomMs)
                    ? Math.max(0.0F, 1.0F - (float) (age - beam.descentMs - beam.prismBloomMs) / beam.splitFlashMs)
                    : 1.0F;

            float r = beam.wrathMode ? 1.0F : primaryRgb[0];
            float g = beam.wrathMode ? 0.22F : primaryRgb[1];
            float b = beam.wrathMode ? 0.20F : primaryRgb[2];

            // 1. Sky Portal Halo at spine[0]
            Vec3 portalPos = beam.spine.get(0);
            double spin = age * 0.004;
            drawHorizontalCircle(buf, mat, portalPos.x, portalPos.y, portalPos.z, beam.wrathMode ? 4.5 : 2.8, 32, r, g, b, fade);
            drawHorizontalCircle(buf, mat, portalPos.x, portalPos.y - 0.25, portalPos.z, beam.wrathMode ? 3.1 : 1.9, 24, 0.98F, 0.95F, 0.85F, fade * 0.9F);
            drawOctahedron(buf, mat, portalPos, beam.wrathMode ? 1.4 : 0.9, spin, 0.98F, 0.98F, 1.0F, fade * 0.85F);

            // 2. Obstacle-avoiding Refraction Rings at every waypoint reached so far!
            double headDist = Math.min(beam.totalSpineLen, (age / 1000.0) * beam.speedBlocksPerSec);
            double acc = 0.0;
            for (int i = 1; i < beam.spine.size(); i++) {
                Vec3 a = beam.spine.get(i - 1);
                Vec3 pt = beam.spine.get(i);
                double segLen = a.distanceTo(pt);
                if (acc + segLen <= headDist + 0.1 && i < beam.spine.size() - 1) {
                    Vec3 dir = pt.subtract(a).normalize();
                    drawOrientedCircle(buf, mat, pt, dir, beam.wrathMode ? 1.9 : 1.15, 16, r, g, b, fade);
                    drawOrientedCircle(buf, mat, pt, dir, beam.wrathMode ? 1.25 : 0.72, 12, 0.98F, 0.98F, 1.0F, fade * 0.9F);
                }
                acc += segLen;
            }

            // 3. Terminal Prism Halo Bloom & Multi-Beam Split Rings
            Vec3 terminal = beam.spine.get(beam.spine.size() - 1);
            if (age >= beam.descentMs) {
                float bloomT = Math.min(1.0F, (float) (age - beam.descentMs) / beam.prismBloomMs);
                double prismRadius = (beam.wrathMode ? 3.2 : 2.0) * (0.4 + bloomT * 0.85);
                drawHorizontalCircle(buf, mat, terminal.x, terminal.y, terminal.z, prismRadius, 28, 0.98F, 0.98F, 1.0F, fade);
                drawOctahedron(buf, mat, terminal, prismRadius * 0.65, spin * 2.4, r, g, b, fade);

                if (age >= beam.descentMs + beam.prismBloomMs) {
                    float splitT = Math.min(1.0F, (float) (age - beam.descentMs - beam.prismBloomMs) / beam.splitFlashMs);
                    for (Vec3 target : beam.splitTargets) {
                        addLine(buf, mat, terminal, target, 0.98F, 0.99F, 1.0F, fade);
                        drawHorizontalCircle(buf, mat, target.x, target.y, target.z,
                                (beam.wrathMode ? 10.0 : 3.4) * splitT, 24, r, g, b, fade);
                    }
                }
            }
        }
    }

    private static void renderOrbitalBeamCores(BufferBuilder buf, Matrix4f mat, Vec3 camPos, long now, float[] primaryRgb) {
        for (SovereignVfxManager.OrbitalBeamVisual beam : SovereignVfxManager.orbitalBeams()) {
            if (beam.spine.size() < 2) {
                continue;
            }
            long age = now - beam.startMs;
            float fade = age > (beam.descentMs + beam.prismBloomMs)
                    ? Math.max(0.0F, 1.0F - (float) (age - beam.descentMs - beam.prismBloomMs) / beam.splitFlashMs)
                    : 1.0F;
            double headDist = Math.min(beam.totalSpineLen, (age / 1000.0) * beam.speedBlocksPerSec);

            float r = beam.wrathMode ? 1.0F : primaryRgb[0];
            float g = beam.wrathMode ? 0.24F : primaryRgb[1];
            float b = beam.wrathMode ? 0.18F : primaryRgb[2];

            float coreW = (beam.wrathMode ? 0.42F : 0.19F) * (0.5F + 0.5F * fade);
            float outerW = coreW * 2.4F;

            // Render active spine segments up to headDist
            double acc = 0.0;
            for (int i = 1; i < beam.spine.size(); i++) {
                Vec3 a = beam.spine.get(i - 1);
                Vec3 pt = beam.spine.get(i);
                double segLen = a.distanceTo(pt);
                if (acc >= headDist) {
                    break;
                }
                Vec3 endPt = (acc + segLen <= headDist) ? pt : a.lerp(pt, (headDist - acc) / Math.max(1.0E-4, segLen));
                drawBillboardBeam(buf, mat, camPos, a, endPt, outerW, r, g, b, fade * 0.42F);
                drawBillboardBeam(buf, mat, camPos, a, endPt, coreW, 0.98F, 0.99F, 1.0F, fade * 0.95F);
                acc += segLen;
            }

            // Render terminal MIRV multi-beam split lances!
            if (age >= beam.descentMs + beam.prismBloomMs) {
                Vec3 terminal = beam.spine.get(beam.spine.size() - 1);
                float subCore = (beam.wrathMode ? 0.30F : 0.14F) * fade;
                for (Vec3 target : beam.splitTargets) {
                    drawBillboardBeam(buf, mat, camPos, terminal, target, subCore * 2.3F, r, g, b, fade * 0.48F);
                    drawBillboardBeam(buf, mat, camPos, terminal, target, subCore, 0.98F, 0.99F, 1.0F, fade * 0.96F);
                }
            }
        }
    }

    private static void drawBillboardBeam(BufferBuilder buf, Matrix4f mat, Vec3 camPos, Vec3 a, Vec3 b, float halfWidth,
                                          float r, float g, float bl, float alpha) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1.0E-6) {
            return;
        }
        Vec3 mid = a.lerp(b, 0.5);
        Vec3 view = camPos.subtract(mid);
        Vec3 side = dir.cross(view);
        if (side.lengthSqr() < 1.0E-6) {
            side = dir.cross(new Vec3(0, 1, 0));
        }
        if (side.lengthSqr() < 1.0E-6) {
            side = new Vec3(1, 0, 0);
        }
        side = side.normalize().scale(halfWidth);

        Vec3 p0 = a.add(side);
        Vec3 p1 = a.subtract(side);
        Vec3 p2 = b.subtract(side);
        Vec3 p3 = b.add(side);

        buf.vertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).color(r, g, bl, alpha).endVertex();
        buf.vertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).color(r, g, bl, alpha).endVertex();
        buf.vertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).color(r, g, bl, alpha).endVertex();
        buf.vertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).color(r, g, bl, alpha).endVertex();
    }

    private static void drawCornerBrackets(BufferBuilder buf, Matrix4f mat, AABB box, float r, float g, float b, float a) {
        double lx = Math.min(0.45, (box.maxX - box.minX) * 0.3);
        double ly = Math.min(0.45, (box.maxY - box.minY) * 0.25);
        double lz = Math.min(0.45, (box.maxZ - box.minZ) * 0.3);

        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};
        for (int xi = 0; xi < 2; xi++) {
            for (int yi = 0; yi < 2; yi++) {
                for (int zi = 0; zi < 2; zi++) {
                    double cx = xs[xi];
                    double cy = ys[yi];
                    double cz = zs[zi];
                    double dx = xi == 0 ? lx : -lx;
                    double dy = yi == 0 ? ly : -ly;
                    double dz = zi == 0 ? lz : -lz;
                    Vec3 c = new Vec3(cx, cy, cz);
                    addLine(buf, mat, c, new Vec3(cx + dx, cy, cz), r, g, b, a);
                    addLine(buf, mat, c, new Vec3(cx, cy + dy, cz), r, g, b, a);
                    addLine(buf, mat, c, new Vec3(cx, cy, cz + dz), r, g, b, a);
                }
            }
        }
    }

    private static void drawWireBox(BufferBuilder buf, Matrix4f mat, AABB box, float r, float g, float b, float a) {
        Vec3 c000 = new Vec3(box.minX, box.minY, box.minZ);
        Vec3 c100 = new Vec3(box.maxX, box.minY, box.minZ);
        Vec3 c010 = new Vec3(box.minX, box.maxY, box.minZ);
        Vec3 c110 = new Vec3(box.maxX, box.maxY, box.minZ);
        Vec3 c001 = new Vec3(box.minX, box.minY, box.maxZ);
        Vec3 c101 = new Vec3(box.maxX, box.minY, box.maxZ);
        Vec3 c011 = new Vec3(box.minX, box.maxY, box.maxZ);
        Vec3 c111 = new Vec3(box.maxX, box.maxY, box.maxZ);

        addLine(buf, mat, c000, c100, r, g, b, a); addLine(buf, mat, c100, c101, r, g, b, a);
        addLine(buf, mat, c101, c001, r, g, b, a); addLine(buf, mat, c001, c000, r, g, b, a);
        addLine(buf, mat, c010, c110, r, g, b, a); addLine(buf, mat, c110, c111, r, g, b, a);
        addLine(buf, mat, c111, c011, r, g, b, a); addLine(buf, mat, c011, c010, r, g, b, a);
        addLine(buf, mat, c000, c010, r, g, b, a); addLine(buf, mat, c100, c110, r, g, b, a);
        addLine(buf, mat, c101, c111, r, g, b, a); addLine(buf, mat, c001, c011, r, g, b, a);
    }

    private static void drawHorizontalCircle(BufferBuilder buf, Matrix4f mat, double cx, double cy, double cz,
                                             double radius, int segs, float r, float g, float b, float a) {
        if (radius <= 0.02 || a <= 0.01F) return;
        for (int i = 0; i < segs; i++) {
            double t0 = 2.0 * Math.PI * i / segs;
            double t1 = 2.0 * Math.PI * (i + 1) / segs;
            addLine(buf, mat,
                    new Vec3(cx + Math.cos(t0) * radius, cy, cz + Math.sin(t0) * radius),
                    new Vec3(cx + Math.cos(t1) * radius, cy, cz + Math.sin(t1) * radius),
                    r, g, b, a);
        }
    }

    private static void drawVerticalCircle(BufferBuilder buf, Matrix4f mat, Vec3 center, double radius, double yaw,
                                           int segs, float r, float g, float b, float a) {
        double cosY = Math.cos(yaw);
        double sinY = Math.sin(yaw);
        for (int i = 0; i < segs; i++) {
            double t0 = 2.0 * Math.PI * i / segs;
            double t1 = 2.0 * Math.PI * (i + 1) / segs;
            Vec3 p0 = center.add(Math.cos(t0) * radius * cosY, Math.sin(t0) * radius, Math.cos(t0) * radius * sinY);
            Vec3 p1 = center.add(Math.cos(t1) * radius * cosY, Math.sin(t1) * radius, Math.cos(t1) * radius * sinY);
            addLine(buf, mat, p0, p1, r, g, b, a);
        }
    }

    private static void drawOrientedCircle(BufferBuilder buf, Matrix4f mat, Vec3 center, Vec3 normal,
                                           double radius, int segs, float r, float g, float b, float a) {
        Vec3 n = normal.normalize();
        Vec3 ref = Math.abs(n.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 u = n.cross(ref).normalize();
        Vec3 v = n.cross(u).normalize();
        for (int i = 0; i < segs; i++) {
            double t0 = 2.0 * Math.PI * i / segs;
            double t1 = 2.0 * Math.PI * (i + 1) / segs;
            Vec3 p0 = center.add(u.scale(Math.cos(t0) * radius)).add(v.scale(Math.sin(t0) * radius));
            Vec3 p1 = center.add(u.scale(Math.cos(t1) * radius)).add(v.scale(Math.sin(t1) * radius));
            addLine(buf, mat, p0, p1, r, g, b, a);
        }
    }

    private static void drawOctahedron(BufferBuilder buf, Matrix4f mat, Vec3 center, double radius, double rot,
                                       float r, float g, float b, float a) {
        Vec3 top = center.add(0, radius * 1.2, 0);
        Vec3 bot = center.add(0, -radius * 1.2, 0);
        Vec3[] eq = new Vec3[4];
        for (int i = 0; i < 4; i++) {
            double ang = rot + i * Math.PI * 0.5;
            eq[i] = center.add(Math.cos(ang) * radius, 0, Math.sin(ang) * radius);
        }
        for (int i = 0; i < 4; i++) {
            Vec3 next = eq[(i + 1) % 4];
            addLine(buf, mat, eq[i], next, r, g, b, a);
            addLine(buf, mat, top, eq[i], r, g, b, a);
            addLine(buf, mat, bot, eq[i], r, g, b, a);
        }
    }

    private static void addLine(BufferBuilder buf, Matrix4f mat, Vec3 a, Vec3 b, float r, float g, float bl, float alpha) {
        buf.vertex(mat, (float) a.x, (float) a.y, (float) a.z).color(r, g, bl, alpha).endVertex();
        buf.vertex(mat, (float) b.x, (float) b.y, (float) b.z).color(r, g, bl, alpha).endVertex();
    }

    private static float[] resolvePrimaryRgb() {
        String preset = SovereignConfig.client().themePreset;
        if ("DUAL_GOLD_CRIMSON".equalsIgnoreCase(preset) || "PURE_DIVINE_GOLD".equalsIgnoreCase(preset)) {
            return new float[]{0.96F, 0.78F, 0.42F};
        }
        if ("BLACKWALL_CRIMSON".equalsIgnoreCase(preset)) {
            return new float[]{1.0F, 0.16F, 0.29F};
        }
        return new float[]{0.22F, 0.95F, 1.0F};
    }
}
