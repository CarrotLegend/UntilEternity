package com.carrot123.until_eternity.mixin.compat.enigmaticlegacy;

import com.aizistral.enigmaticlegacy.handlers.EnigmaticUpdateHandler;
import com.carrot123.until_eternity.UntilEternity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EnigmaticUpdateHandler.class, remap = false)
public abstract class EnigmaticUpdateHandlerMixin {
    @Inject(method = "getNewestVersion", at = @At("HEAD"), cancellable = true)
    private static void fuckyou(CallbackInfo ci) {
        UntilEternity.LOGGER.info("已优化Enigmatic Legacy模组加载速度其一：EnigmaticUpdate");
        ci.cancel();
    }
}
