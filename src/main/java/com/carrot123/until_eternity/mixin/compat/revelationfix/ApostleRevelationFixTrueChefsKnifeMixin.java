package com.carrot123.until_eternity.mixin.compat.revelationfix;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.bawnorton.mixinsquared.TargetHandler;
import com.carrot123.until_eternity.combat.TrueChefsKnifeAbsoluteDamageContext;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeConfigSpec;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import z1gned.goetyrevelation.config.ModConfig;
import z1gned.goetyrevelation.util.ApollyonAbilityHelper;

@Pseudo
@Mixin(value = Apostle.class, priority = 1500, remap = false)
public abstract class ApostleRevelationFixTrueChefsKnifeMixin {
    @TargetHandler(mixin = "com.mega.revelationfix.mixin.goety.ApollyonMixin", name = "revelaionfix$getHitCooldown")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/syncher/SynchedEntityData;get(Lnet/minecraft/network/syncher/EntityDataAccessor;)Ljava/lang/Object;", remap = true), remap = false)
    private <T> T untilEternity$ignoreRevelationFixHitCooldown(SynchedEntityData instance, EntityDataAccessor<T> key, Operation<T> original) {
        return (T) (untilEternity$isKnifeActive() ? 0 : original.call(instance, key));
    }

    @Dynamic
    @TargetHandler(mixin = "com.mega.revelationfix.mixin.goety.ApollyonMixin", name = "m_21153_")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lz1gned/goetyrevelation/util/ApollyonAbilityHelper;allTitlesApostle_1_20_1$getHitCooldown()I", remap = false), remap = false, require = 0)
    private int untilEternity$ignoreGoetyRevelationHitCooldown(ApollyonAbilityHelper instance, Operation<Integer> original) {
        if (untilEternity$isKnifeActive()) {
            return 0;
        }

        return original.call(instance);
    }

    @Dynamic
    @TargetHandler(mixin = "com.mega.revelationfix.mixin.goety.ApollyonMixin", name = "m_21153_")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeConfigSpec$ConfigValue;get()Ljava/lang/Object;", remap = false), remap = false, require = 0)
    private Object untilEternity$removeConfiguredHurtLimit(ForgeConfigSpec.ConfigValue<?> value, Operation<Object> original) {
        Object result = original.call(value);

        if (untilEternity$isKnifeActive()
                && value == ModConfig.APOLLYON_HURT_LIMIT) {
            return Double.POSITIVE_INFINITY;
        }

        return result;
    }

    @Dynamic
    @TargetHandler(mixin = "com.mega.revelationfix.mixin.goety.ApollyonMixin", name = "m_21153_")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(FF)F", remap = false), remap = false, require = 0)
    private float untilEternity$removeFinalFloatCaps(float a, float b, Operation<Float> original) {
        if (untilEternity$isKnifeActive()) {
            return a;
        }

        return original.call(a, b);
    }

    @Unique
    private boolean untilEternity$isKnifeActive() {
        return TrueChefsKnifeAbsoluteDamageContext.isActiveFor((LivingEntity) (Object) this);
    }
}
