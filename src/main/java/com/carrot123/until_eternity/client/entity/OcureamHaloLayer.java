package com.carrot123.until_eternity.client.entity;

import com.carrot123.until_eternity.UntilEternity;
import com.carrot123.until_eternity.entity.OcureamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Draws the glowing "Buddha's light" disc behind Ocuream's head. The disc is attached to the torso
 * bone so it stays behind the head while the head itself turns, and it follows the model through
 * animations instead of being a separate billboard.
 */
public class OcureamHaloLayer extends GeoRenderLayer<OcureamEntity> {
    private static final ResourceLocation HALO_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(UntilEternity.MODID, "textures/entity/ocuream_halo.png");
    private static final RenderType HALO_RENDER_TYPE =
            RenderType.entityTranslucentEmissive(HALO_TEXTURE, false);
    /** Head centre is at y=43 model pixels; float the disc behind the head and its hat brim. */
    private static final float HALO_CENTER_Y = 43.0F / 16.0F;
    private static final float HALO_Z = 9.0F / 16.0F;
    private static final float HALO_RADIUS = 24.0F / 16.0F;
    /** Degrees per tick; one full turn every 12 seconds. */
    private static final float HALO_SPIN_SPEED = 1.5F;

    public OcureamHaloLayer(GeoRenderer<OcureamEntity> renderer) {
        super(renderer);
    }

    @Override
    public void renderForBone(PoseStack poseStack, OcureamEntity animatable, GeoBone bone, RenderType renderType,
                              MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                              int packedLight, int packedOverlay) {
        if (!"BADY_UP".equals(bone.getName())) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0D, HALO_CENTER_Y, HALO_Z);
        float time = animatable.tickCount + partialTick;
        poseStack.mulPose(Axis.ZP.rotationDegrees(time * HALO_SPIN_SPEED));
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        VertexConsumer halo = bufferSource.getBuffer(HALO_RENDER_TYPE);
        halo.vertex(pose, -HALO_RADIUS, -HALO_RADIUS, 0.0F).color(255, 255, 255, 255)
                .uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 0.0F, 1.0F).endVertex();
        halo.vertex(pose, -HALO_RADIUS, HALO_RADIUS, 0.0F).color(255, 255, 255, 255)
                .uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 0.0F, 1.0F).endVertex();
        halo.vertex(pose, HALO_RADIUS, HALO_RADIUS, 0.0F).color(255, 255, 255, 255)
                .uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 0.0F, 1.0F).endVertex();
        halo.vertex(pose, HALO_RADIUS, -HALO_RADIUS, 0.0F).color(255, 255, 255, 255)
                .uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 0.0F, 1.0F).endVertex();
        poseStack.popPose();
        bufferSource.getBuffer(renderType);
    }
}
