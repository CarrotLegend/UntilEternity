package com.carrot123.until_eternity.client.entity;

import com.carrot123.until_eternity.entity.OcureamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Dash afterimages: the dash animation throws the model forward and then pulls it back, so the trail
 * has to sit on the opposite side of the current motion each frame - behind the model while it
 * lunges forward, in front of it while it slides back.
 *
 * <p>GeoRenderLayer callbacks run outside {@code actuallyRender}'s yaw rotation, so the pose stack
 * is world-aligned here. Offsets are built from the body yaw instead of local Z.</p>
 */
public class OcureamDashTrailLayer extends GeoRenderLayer<OcureamEntity> {
    private static final int TRAIL_COPIES = 5;
    private static final float COPY_SPACING = 1.1F;
    /** The root bone is in model pixels; only draw the trail while it is really displaced. */
    private static final float MIN_DASH_OFFSET = 64.0F;
    /** Root motion smaller than this is treated as the animation's hold, keeping the last direction. */
    private static final float MIN_MOTION = 0.25F;
    private final Map<OcureamEntity, TrailState> states = new WeakHashMap<>();

    public OcureamDashTrailLayer(GeoRenderer<OcureamEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, OcureamEntity animatable, BakedGeoModel bakedModel, RenderType renderType,
                       MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                       int packedLight, int packedOverlay) {
        if (!animatable.isDashing()) {
            states.remove(animatable);
            return;
        }
        GeoBone root = getGeoModel().getBone("bone").orElse(null);
        if (root == null) {
            return;
        }
        TrailState state = states.computeIfAbsent(animatable, entity -> new TrailState());
        float rootZ = root.getPosZ();
        if (!state.initialized) {
            state.initialized = true;
            state.lastRootZ = rootZ;
        } else {
            float delta = rootZ - state.lastRootZ;
            state.lastRootZ = rootZ;
            if (Math.abs(delta) > MIN_MOTION) {
                // rootZ decreasing = model lunging forward, so the trail belongs behind it.
                state.localZDirection = delta < 0.0F ? 1.0F : -1.0F;
            }
        }
        if (rootZ > -MIN_DASH_OFFSET) {
            return;
        }
        ResourceLocation texture = getTextureResource(animatable);
        RenderType trail = RenderType.entityTranslucentEmissive(texture);
        float yaw = Mth.rotLerp(partialTick, animatable.yBodyRotO, animatable.yBodyRot);
        double offsetX = Mth.sin(yaw * Mth.DEG_TO_RAD) * state.localZDirection;
        double offsetZ = -Mth.cos(yaw * Mth.DEG_TO_RAD) * state.localZDirection;
        for (int i = 1; i <= TRAIL_COPIES; i++) {
            poseStack.pushPose();
            poseStack.translate(offsetX * i * COPY_SPACING, 0.0D, offsetZ * i * COPY_SPACING);
            getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, trail,
                    bufferSource.getBuffer(trail), partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    0.8F, 0.9F, 1.0F, 0.3F / i);
            poseStack.popPose();
        }
    }

    private static final class TrailState {
        private float lastRootZ;
        /** +1 = local +Z (behind the facing), -1 = local -Z (in front of it). */
        private float localZDirection = 1.0F;
        private boolean initialized;
    }
}
