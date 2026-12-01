
package com.carrot123.until_eternity.mixin;

import com.carrot123.until_eternity.compat.eternalcareer.ChefRankHelper;
import com.carrot123.until_eternity.compat.goetyrevelation.VenomousWhipUpgradeHelper;
import com.carrot123.until_eternity.compat.ironsspellbooks.StaffAffixHelper;
import com.carrot123.until_eternity.tarot.TarotCardHelper;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
public abstract class ItemStackHoverNameMixin {
    @ModifyReturnValue(method = "getHoverName()Lnet/minecraft/network/chat/Component;", at = @At("RETURN"))
    private Component untilEternity$composeDisplayName(Component original) {
        ItemStack stack = (ItemStack) (Object) this;

        Component result = original.copy();

        result = StaffAffixHelper.composeHoverName(stack, result);
        result = ChefRankHelper.composeHoverName(stack, result);
        result = TarotCardHelper.composeHoverName(stack, result);
        result = VenomousWhipUpgradeHelper.composeHoverName(stack, result);

        return result;
    }
}
