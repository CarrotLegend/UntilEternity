
package com.carrot123.until_eternity.mixin.compat.soulcurse;

import com.carrot123.until_eternity.compat.soulcurse.SoulCurioReloadGuard;
import net.minecraft.nbt.Tag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.common.capability.CurioInventoryCapability;

@Mixin(value = CurioInventoryCapability.CurioInventoryWrapper.class, remap = false)
public abstract class CurioInventorySoulReloadMixin {
    @Inject(method = "readTag", at = @At(value = "HEAD"), remap = false)
    private void untilEternity$beginSoulCurioRestore(Tag nbt, CallbackInfo ci) {
        SoulCurioReloadGuard.enter();
    }

    @Inject(method = "readTag", at = @At(value = "RETURN"), remap = false)
    private void untilEternity$endSoulCurioRestore(Tag nbt, CallbackInfo ci) {
        SoulCurioReloadGuard.exit();
    }
}
