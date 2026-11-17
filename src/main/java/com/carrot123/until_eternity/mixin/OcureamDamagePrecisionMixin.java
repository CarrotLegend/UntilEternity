package com.carrot123.until_eternity.mixin;

import com.carrot123.until_eternity.entity.OcureamEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class OcureamDamagePrecisionMixin {
    @WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
    private void untilEternity$applyOcureamDamage(LivingEntity entity, float health, Operation<Void> original,
                                                 @Local(argsOnly = true) DamageSource source,
                                                 @Local(ordinal = 1) float damage) {
        if (entity instanceof OcureamEntity ocuream && ocuream.applyFinalDamage(source, damage)) {
            return;
        }
        original.call(entity, health);
    }
}
