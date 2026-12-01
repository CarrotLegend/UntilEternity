package com.carrot123.until_eternity.mixin.compat.goety;

import com.Polarice3.Goety.utils.ModDamageSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = ModDamageSource.class, remap = false)
public abstract class ModDamageSourceCompatMixin {
    @Shadow
    public static DamageSource getDamageSource(Level level, ResourceKey<DamageType> type, EntityType<?>... toIgnore) {
        throw new AssertionError();
    }

    @Unique
    private static DamageSource untilEternity$getDamageSource(Level level, ResourceKey<DamageType> type) {
        return getDamageSource(level, type, new EntityType<?>[0]);
    }
}
