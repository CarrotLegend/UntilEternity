package com.carrot123.until_eternity.mixin.compat.legendarymonsters;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.miauczel.legendary_monsters.entity.ai.ChoruslingAttackGoal")
public abstract class ChoruslingAttackGoalMixin {
    @WrapOperation(
            method = "performAttack(Lnet/minecraft/world/entity/LivingEntity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;isBlocking()Z",
                    ordinal = 0,
                    remap = true),
            remap = false,
            require = 1,
            expect = 1,
            allow = 1)
    private boolean untilEternity$skipInfectionWithoutTarget(
            LivingEntity target, Operation<Boolean> original) {
        return target == null || original.call(target);
    }

    @WrapOperation(
            method = "performAttack(Lnet/minecraft/world/entity/LivingEntity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z",
                    ordinal = 0,
                    remap = true),
            remap = false,
            require = 1,
            expect = 1,
            allow = 1)
    private boolean untilEternity$skipEffectWithoutTarget(
            LivingEntity target, MobEffectInstance effect, Operation<Boolean> original) {
        return target != null && original.call(target, effect);
    }
}
