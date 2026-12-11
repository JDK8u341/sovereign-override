package com.sovereign.override.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sovereign.override.entity.TestHorrorDummyEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/**
 * Pure geometric crimson wireframe monolith renderer for TestHorrorDummyEntity.
 * Zero texture dependencies; 100% compatible with Vanilla, Sodium/Embeddium, Iris/Oculus, and Veil.
 */
public class TestHorrorDummyRenderer extends EntityRenderer<TestHorrorDummyEntity> {
    private static final ResourceLocation FALLBACK_TEXTURE = new ResourceLocation("minecraft", "textures/misc/white.png");

    public TestHorrorDummyRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(TestHorrorDummyEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        poseStack.pushPose();

        double w = entity.getBbWidth() * 0.5;
        double h = entity.getBbHeight();
        AABB outer = new AABB(-w, 0.0, -w, w, h, w);
        AABB inner = new AABB(-w * 0.55, h * 0.15, -w * 0.55, w * 0.55, h * 0.85, w * 0.55);

        VertexConsumer lines = buffer.getBuffer(RenderType.lines());
        // Surgical Crimson outer anomaly frame
        LevelRenderer.renderLineBox(poseStack, lines, outer, 1.0F, 0.16F, 0.29F, 1.0F);
        // Pure White core frame
        LevelRenderer.renderLineBox(poseStack, lines, inner, 0.96F, 0.97F, 0.98F, 0.9F);

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(TestHorrorDummyEntity entity) {
        return FALLBACK_TEXTURE;
    }
}
