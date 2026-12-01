package com.carrot123.until_eternity.mixin.compat.enigmaticlegacy;

import com.aizistral.enigmaticlegacy.handlers.DevotedBelieversHandler;
import com.carrot123.until_eternity.UntilEternity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.UUID;

@Mixin(value = DevotedBelieversHandler.class, remap = false)
public abstract class DevotedBelieversHandlerMixin {
    @Inject(method = "loadDevotedBelievers", at = @At("HEAD"), cancellable = true)
    private static void fuckyou(CallbackInfoReturnable<Map<String, UUID>> cir) {
        UntilEternity.LOGGER.info("已优化Enigmatic Legacy模组加载速度其二：DevotedBelievers");
        cir.setReturnValue(Map.of());
    }
}
