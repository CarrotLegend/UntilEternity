package com.carrot123.until_eternity.mixin.compat.irons_spellbooks;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.EchoingStrikeEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.HashMap;
import java.util.Map;

@Mixin(value = DamageSources.class, remap = false)
public abstract class DamageSourcesEchoingStrikeVoidEchoMixin {
    @Unique
    private static final ResourceLocation VOID_ECHO = ResourceLocation.fromNamespaceAndPath("kaleidoscope_end", "void_echo");

    @WrapMethod(method = "applyDamage(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/damagesource/DamageSource;)Z")
    private static boolean untilEternity$preventEchoingStrikeVoidEcho(Entity target, float baseAmount, DamageSource damageSource, Operation<Boolean> original) {
        if (!(damageSource.getDirectEntity() instanceof EchoingStrikeEntity)) {
            return original.call(target, baseAmount, damageSource);
        }

        if (!(damageSource.getEntity() instanceof LivingEntity attacker)) {
            return original.call(target, baseAmount, damageSource);
        }

        ItemStack weapon = attacker.getMainHandItem();

        if (weapon.isEmpty()) {
            return original.call(target, baseAmount, damageSource);
        }

        Enchantment voidEcho = ForgeRegistries.ENCHANTMENTS.getValue(VOID_ECHO);

        if (voidEcho == null) {
            return original.call(target, baseAmount, damageSource);
        }

        int level = weapon.getEnchantmentLevel(voidEcho);

        if (level <= 0) {
            return original.call(target, baseAmount, damageSource);
        }

        Map<Enchantment, Integer> enchantments = new HashMap<>(EnchantmentHelper.getEnchantments(weapon));

        enchantments.remove(voidEcho);
        EnchantmentHelper.setEnchantments(enchantments, weapon);

        try {
            return original.call(target, baseAmount, damageSource);
        } finally {
            Map<Enchantment, Integer> current = new HashMap<>(EnchantmentHelper.getEnchantments(weapon));

            current.put(voidEcho, level);
            EnchantmentHelper.setEnchantments(current, weapon);
        }
    }
}