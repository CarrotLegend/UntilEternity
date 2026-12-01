package com.carrot123.until_eternity.client.entity;

import com.carrot123.until_eternity.entity.OcureamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * The "golden body" shield: while Ocuream is invulnerable it is covered by the same scrolling
 * energy swirl that the Wither uses in its second phase.
 */
public class OcureamShieldLayer extends GeoRenderLayer<OcureamEntity> {
    private static final ResourceLocation WITHER_ARMOR =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/wither/wither_armor.png");

    public OcureamShieldLayer(GeoRenderer<OcureamEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, OcureamEntity animatable, BakedGeoModel bakedModel, RenderType renderType,
                       MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                       int packedLight, int packedOverlay) {
        if (!animatable.isShielded()) {
            return;
        }
        float time = animatable.tickCount + partialTick;
        RenderType shield = RenderType.energySwirl(WITHER_ARMOR,
                Mth.cos(time * 0.02F) * 3.0F % 1.0F, time * 0.01F % 1.0F);
        getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, shield,
                bufferSource.getBuffer(shield), partialTick, packedLight, OverlayTexture.NO_OVERLAY,
                0.5F, 0.5F, 0.5F, 1.0F);
    }
}
