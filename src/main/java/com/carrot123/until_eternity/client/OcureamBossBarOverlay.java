package com.carrot123.until_eternity.client;

import com.carrot123.until_eternity.UntilEternity;
import com.carrot123.until_eternity.entity.OcureamEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Replaces the vanilla boss bar of Ocuream with the custom spear-shaped bar texture.
 */
@Mod.EventBusSubscriber(modid = UntilEternity.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class OcureamBossBarOverlay {
    private static final ResourceLocation BAR_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(UntilEternity.MODID, "textures/gui/ocuream_bossbar.png");
    private static final int TEXTURE_WIDTH = 256;
    private static final int TEXTURE_HEIGHT = 64;
    /** The frame is the top half of the texture; the fill is the separate golden line below it. */
    private static final int FRAME_SOURCE_X = 28;
    private static final int FRAME_SOURCE_Y = 0;
    private static final int FRAME_WIDTH = 212;
    private static final int FRAME_HEIGHT = 33;
    private static final int FILL_SOURCE_X = 37;
    private static final int FILL_SOURCE_Y = 47;
    private static final int FILL_SOURCE_WIDTH = 180;
    private static final int FILL_SOURCE_HEIGHT = 6;
    /** Y of the spear shaft inside the frame, where the fill line is composited. */
    private static final int FILL_DEST_Y = 16;

    private OcureamBossBarOverlay() {
    }

    @SubscribeEvent
    public static void onBossBarProgress(CustomizeGuiOverlayEvent.BossEventProgress event) {
        LerpingBossEvent bossBar = event.getBossEvent();
        if (!OcureamEntity.isOcureamBossBar(bossBar.getName())) {
            return;
        }
        event.setCanceled(true);
        event.setIncrement(FRAME_HEIGHT + 14);

        GuiGraphics graphics = event.getGuiGraphics();
        int screenWidth = event.getWindow().getGuiScaledWidth();
        int x = (screenWidth - FRAME_WIDTH) / 2;
        int y = event.getY();
        graphics.blit(BAR_TEXTURE, x, y, (float) FRAME_SOURCE_X, (float) FRAME_SOURCE_Y,
                FRAME_WIDTH, FRAME_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);

        float progress = Mth.clamp(bossBar.getProgress(), 0.0F, 1.0F);
        if (progress > 0.0F) {
            int filled = Math.round(FILL_SOURCE_WIDTH * progress);
            if (filled > 0) {
                graphics.blit(BAR_TEXTURE, x + FILL_SOURCE_X - FRAME_SOURCE_X, y + FILL_DEST_Y,
                        (float) FILL_SOURCE_X, (float) FILL_SOURCE_Y,
                        filled, FILL_SOURCE_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
            }
        }

        Component name = bossBar.getName();
        graphics.drawCenteredString(Minecraft.getInstance().font, name, screenWidth / 2, y - 10, 0xFFFFFF);
    }
}
