package com.carrot123.until_eternity.item;

import com.carrot123.until_eternity.UntilEternity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 调试棒持有免疫：全类伤害、击退、死亡效果免疫。
 */
@Mod.EventBusSubscriber(
        modid = UntilEternity.MODID,
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public final class DebugStickEvents {
    private DebugStickEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (isHolding(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (isHolding(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (isHolding(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingKnockBack(LivingKnockBackEvent event) {
        if (isHolding(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isHolding(player)) {
            return;
        }
        event.setCanceled(true);
        player.setHealth(player.getMaxHealth());
        player.setAbsorptionAmount(0.0F);
        player.invulnerableTime = 20;
        player.hurtTime = 0;
        player.hurtDuration = 0;
        player.clearFire();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !isHolding(event.player)) {
            return;
        }
        Player player = event.player;
        player.setHealth(player.getMaxHealth());
        player.setAbsorptionAmount(0.0F);
        player.invulnerableTime = 20;
        player.hurtTime = 0;
        player.hurtDuration = 0;
        player.clearFire();
    }

    public static boolean isHolding(LivingEntity entity) {
        if (!(entity instanceof Player player) || player.getInventory() == null) {
            return false;
        }
        Item item = DebugStickRegistry.get();
        return item != null
                && (player.getMainHandItem().is(item) || player.getOffhandItem().is(item));
    }
}
