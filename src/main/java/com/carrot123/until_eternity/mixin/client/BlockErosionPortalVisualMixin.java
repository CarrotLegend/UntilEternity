package com.carrot123.until_eternity.mixin.client;

import com.carrot123.until_eternity.client.portal.PortalVisualTracker;
import com.carrot123.until_eternity.client.portal.PortalVisualType;
import com.eeeab.eeeabsmobs.sever.block.BlockErosionPortal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlockErosionPortal.class, remap = false)
abstract class BlockErosionPortalVisualMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true, remap = true)
    private void untilEternity$handleImmortalPortalVisual(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo callbackInfo) {
        if (!entity.canChangeDimensions()) {
            callbackInfo.cancel();
            return;
        }

        PortalVisualTracker.markIfLocalPlayer(entity, PortalVisualType.IMMORTAL);

        entity.handleInsidePortal(pos);
        callbackInfo.cancel();
    }
}
