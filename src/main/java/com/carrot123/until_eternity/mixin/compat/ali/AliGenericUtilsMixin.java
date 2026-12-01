package com.carrot123.until_eternity.mixin.compat.ali;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.yanny.ali.compatibility.common.GenericUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/// Last-resort guard for the same AdvancedLootInfo bug: if its loot data never arrives, the client
/// thread must not wait forever. After a bounded wait the registration is completed with empty data,
/// which ALI handles by registering nothing.
@Mixin(value = GenericUtils.class, remap = false)
public abstract class AliGenericUtilsMixin {
    @WrapOperation(method = "register", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/CompletableFuture;get()Ljava/lang/Object;", remap = false), remap = false)
    private static Object untilEternity$awaitLootData(CompletableFuture<?> future, Operation<Object> original) throws Throwable {
        try {
            return future.get(20L, TimeUnit.SECONDS);
        } catch (TimeoutException timeout) {
            return new byte[0];
        }
    }
}
