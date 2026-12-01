package com.carrot123.until_eternity.mixin.compat.goety;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.carrot123.until_eternity.compat.goety.GoetyFocusCastContext;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = DarkWand.class, remap = false)
public abstract class DarkWandFocusCastMixin {
    @WrapMethod(method = "onUseTick", remap = true)
    private void untilEternity$trackUseTick(Level worldIn, LivingEntity livingEntityIn, ItemStack stack, int count, Operation<Void> original) {
        ISpell spell = untilEternity$getSpell(stack);

        if (spell == null) {
            original.call(worldIn, livingEntityIn, stack, count);
            return;
        }

        GoetyFocusCastContext.withPlayerCast(livingEntityIn, spell, () -> original.call(worldIn, livingEntityIn, stack, count));
    }

    @WrapMethod(method = "releaseUsing", remap = true)
    private void untilEternity$trackReleaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int useTimeRemaining, Operation<Void> original) {
        ISpell spell = untilEternity$getSpell(stack);

        if (spell == null) {
            original.call(stack, level, livingEntity, useTimeRemaining);
            return;
        }

        GoetyFocusCastContext.withPlayerCast(livingEntity, spell, () -> original.call(stack, level, livingEntity, useTimeRemaining));
    }

    @WrapMethod(method = "MagicResults(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/Polarice3/Goety/api/magic/ISpell;)V", remap = false)
    private void untilEternity$trackMagicResults(ItemStack stack, Level worldIn, LivingEntity caster, ISpell spell, Operation<Void> original) {
        if (spell == null) {
            original.call(stack, worldIn, caster, null);
            return;
        }

        GoetyFocusCastContext.withPlayerCast(caster, spell, () -> original.call(stack, worldIn, caster, spell));
    }

    @Unique
    private ISpell untilEternity$getSpell(ItemStack stack) {
        return ((DarkWand) (Object) this).getSpell(stack);
    }
}