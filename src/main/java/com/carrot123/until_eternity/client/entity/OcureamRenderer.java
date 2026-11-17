package com.carrot123.until_eternity.client.entity;

import com.carrot123.until_eternity.entity.OcureamEntity;
import com.carrot123.until_eternity.registry.ModEntities;
import com.carrot123.until_eternity.until_eternity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid = until_eternity.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class OcureamRenderer extends GeoEntityRenderer<OcureamEntity> {
    public OcureamRenderer(EntityRendererProvider.Context context) {
        super(context, new OcureamModel());
        shadowRadius = 0.6F;
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.OCUREAM.get(), OcureamRenderer::new);
    }
}
