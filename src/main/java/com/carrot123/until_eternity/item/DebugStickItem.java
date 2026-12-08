package com.carrot123.until_eternity.item;

import com.carrot123.until_eternity.entity.OcureamEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 调试棒：只在创造模式标签页出现，无配方/战利品。
 * 攻防机制沿用黄粱一梦——持有免疫、左键终焉收束，介绍栏为空。
 */
public final class DebugStickItem extends Item {
    public DebugStickItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (player.level().isClientSide) {
            return true;
        }
        if (entity instanceof LivingEntity target && target != player && target.isAlive()) {
            target.invulnerableTime = 0;
            target.hurtTime = 10;
            trueKill(player, target);
        }
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("调试棒");
    }

    /**
     * 终焉收束：普通目标 0 血 + die；奥库瑞姆走专用强制击杀（跳过阶段，直接死亡演出）。
     */
    public static void trueKill(Player player, LivingEntity target) {
        if (target.level().isClientSide || !target.isAlive()) {
            return;
        }
        if (target instanceof OcureamEntity ocuream) {
            ocuream.forceKill(target.damageSources().genericKill());
            return;
        }
        target.setHealth(0.0F);
        target.die(target.damageSources().genericKill());
    }
}
