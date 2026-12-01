package com.carrot123.until_eternity.mixin;

import com.carrot123.until_eternity.util.InfinityArrowHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BowItem.class)
public abstract class BowItemInfinityMixin {
    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ArrowItem;isInfinite(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Z", remap = false))
    private boolean untilEternity$allowAnyArrowItem(ArrowItem arrow, ItemStack stack, ItemStack bow, Player player, Operation<Boolean> original) {
        boolean originalResult = original.call(arrow, stack, bow, player);
        return originalResult || InfinityArrowHelper.isInfinite(stack, bow);
    }
}
