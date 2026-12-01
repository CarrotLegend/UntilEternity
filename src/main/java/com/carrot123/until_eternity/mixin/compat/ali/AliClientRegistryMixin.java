package com.carrot123.until_eternity.mixin.compat.ali;

import com.yanny.ali.manager.AliClientRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;

/// AdvancedLootInfo 1.9.1 clears its already received loot data when a tag update arrives after
/// login, but never asks the server to send it again. `GenericUtils.register` then blocks the
/// client thread forever on the new, never completed future. Keeping the received data around makes
/// register process it instantly instead.
@Mixin(value = AliClientRegistry.class, remap = false)
public abstract class AliClientRegistryMixin {
    @Shadow(remap = false)
    public abstract CompletableFuture<byte[]> getCurrentDataFuture();

    @Inject(method = "reloadLootData", at = @At("HEAD"), cancellable = true, remap = false)
    private void untilEternity$keepReceivedLootData(CallbackInfo ci) {
        CompletableFuture<byte[]> current = getCurrentDataFuture();
        if (current != null && current.isDone() && !current.isCancelled()) {
            ci.cancel();
        }
    }
}
