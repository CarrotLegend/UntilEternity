package com.carrot123.until_eternity.mixin;

import com.carrot123.until_eternity.entity.OcureamHealthLimit;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AttributeInstance.class)
public abstract class OcureamAttributeInstanceMixin implements OcureamHealthLimit {
    @Unique
    private boolean untilEternity$ocureamHealth;

    @Shadow
    protected abstract void setDirty();

    @Override
    public void untilEternity$enableOcureamHealthLimit() {
        untilEternity$ocureamHealth = true;
        setDirty();
    }

    @WrapOperation(method = "calculateValue", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/attributes/Attribute;sanitizeValue(D)D"))
    private double untilEternity$extendOcureamHealth(Attribute attribute, double value, Operation<Double> original) {
        double sanitized = original.call(attribute, value);
        if (untilEternity$ocureamHealth && Double.isFinite(value) && value > sanitized) {
            return Math.max(sanitized, Math.min(value, MINIMUM_CAP));
        }
        return sanitized;
    }
}
