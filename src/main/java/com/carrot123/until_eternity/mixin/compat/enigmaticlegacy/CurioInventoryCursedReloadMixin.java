package com.carrot123.until_eternity.mixin.compat.enigmaticlegacy;

import com.carrot123.until_eternity.compat.enigmaticlegacy.CursedCurioReloadGuard;
import net.minecraft.nbt.Tag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.common.capability.CurioInventoryCapability;

@Mixin(value = CurioInventoryCapability.CurioInventoryWrapper.class, remap = false)
public abstract class CurioInventoryCursedReloadMixin {
    @Inject(method = "readTag", at = @At(value = "HEAD"), remap = false)
    private void untilEternity$beginCursedCurioRestore(Tag nbt, CallbackInfo ci) {
        CursedCurioReloadGuard.enter();
    }

    @Inject(method = "readTag", at = @At(value = "RETURN"), remap = false)
    private void untilEternity$endCursedCurioRestore(Tag nbt, CallbackInfo ci) {
        CursedCurioReloadGuard.exit();
    }
}