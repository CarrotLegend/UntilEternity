package com.carrot123.until_eternity.compat.goetyrevelation;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.carrot123.until_eternity.UntilEternity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Trial Apollyon's true/fake health guard.
 *
 * <p>The visible boss bar is the <b>fake health</b> layer. While the guard is active,
 * all regular damage is subtracted from the fake layer only; the real health stored in
 * {@link #KEY_TRUE} is untouched. When the fake layer reaches 0, the guard breaks and
 * the entity's actual health is set to the stored true health, so the boss bar switches
 * to the real layer. After that, normal Apostle damage handling applies again.</p>
 *
 * <p>Only trial Apostle entities are affected (the trial run marker is applied by
 * {@code TrialMonumentBlockEntity}); externally spawned Apostles are left untouched.</p>
 */
@Mod.EventBusSubscriber(modid = UntilEternity.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ApostleGuardState {
    private static final String TRIAL_RUN_KEY = "UntilEternityTrialRun";

    private static final String KEY_INITIALIZED = "UntilEternityApostleGuardInitialized";
    private static final String KEY_ACTIVE = "UntilEternityApostleGuardActive";
    private static final String KEY_FAKE = "UntilEternityApostleGuardFakeHealth";
    private static final String KEY_TRUE = "UntilEternityApostleGuardTrueHealth";
    private static final String KEY_NEXT_HURT = "UntilEternityApostleGuardNextHurt";

    /** Same cadence as a normal 10-tick hurt cooldown. */
    private static final long GUARD_HURT_COOLDOWN_TICKS = 10L;

    private ApostleGuardState() {
    }

    public static void initialize(Apostle apostle) {
        if (apostle.level().isClientSide) {
            return;
        }

        CompoundTag data = apostle.getPersistentData();
        if (data.getBoolean(KEY_INITIALIZED)) {
            return;
        }

        float maxHealth = apostle.getMaxHealth();
        if (maxHealth <= 0.0F) {
            return;
        }

        float trueHealth = Math.max(0.0F, Math.min(apostle.getHealth(), maxHealth));
        float fakeHealth = maxHealth;

        data.putBoolean(KEY_INITIALIZED, true);
        data.putBoolean(KEY_ACTIVE, true);
        data.putFloat(KEY_TRUE, trueHealth);
        data.putFloat(KEY_FAKE, fakeHealth);
        data.putLong(KEY_NEXT_HURT, 0L);

        apostle.setHealth(fakeHealth);
    }

    public static boolean isGuardActive(Apostle apostle) {
        CompoundTag data = apostle.getPersistentData();
        return data.getBoolean(KEY_INITIALIZED) && data.getBoolean(KEY_ACTIVE);
    }

    public static float fakeHealth(Apostle apostle) {
        return apostle.getPersistentData().getFloat(KEY_FAKE);
    }

    public static float trueHealth(Apostle apostle) {
        return apostle.getPersistentData().getFloat(KEY_TRUE);
    }

    /**
     * Breaks the fake layer immediately and exposes the stored true health.
     */
    public static void breakGuard(Apostle apostle) {
        CompoundTag data = apostle.getPersistentData();
        float trueHealth = data.getFloat(KEY_TRUE);

        data.putBoolean(KEY_ACTIVE, false);
        data.putFloat(KEY_FAKE, 0.0F);
        apostle.setHealth(Math.max(0.0F, Math.min(trueHealth, apostle.getMaxHealth())));
        apostle.hurtTime = 10;
    }

    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Entity entity = event.getEntity();
        if (!(entity instanceof Apostle apostle)) {
            return;
        }

        CompoundTag data = apostle.getPersistentData();
        if (!data.hasUUID(TRIAL_RUN_KEY)) {
            return;
        }

        if (!data.getBoolean(KEY_INITIALIZED)) {
            initialize(apostle);
            return;
        }

        if (data.getBoolean(KEY_ACTIVE)) {
            float fakeHealth = data.getFloat(KEY_FAKE);
            apostle.setHealth(Math.max(0.0F, Math.min(fakeHealth, apostle.getMaxHealth())));
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Apostle apostle)) {
            return;
        }

        CompoundTag data = apostle.getPersistentData();
        if (!data.getBoolean(KEY_INITIALIZED) || !data.getBoolean(KEY_ACTIVE)) {
            return;
        }
        if (event.getSource().is(DamageTypes.GENERIC_KILL)) {
            return;
        }

        event.setCanceled(true);

        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }

        long now = apostle.level().getGameTime();
        long nextHurt = data.getLong(KEY_NEXT_HURT);
        if (now < nextHurt) {
            return;
        }
        data.putLong(KEY_NEXT_HURT, now + GUARD_HURT_COOLDOWN_TICKS);

        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity living) {
            apostle.setLastHurtByMob(living);
            if (living instanceof Player player) {
                apostle.setLastHurtByPlayer(player);
            }
        }

        float fakeHealth = data.getFloat(KEY_FAKE) - amount;
        apostle.hurtTime = 10;
        apostle.invulnerableTime = 10;

        if (fakeHealth <= 0.0F) {
            breakGuard(apostle);
        } else {
            data.putFloat(KEY_FAKE, fakeHealth);
            apostle.setHealth(fakeHealth);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Apostle apostle)) {
            return;
        }

        CompoundTag data = apostle.getPersistentData();
        if (!data.getBoolean(KEY_INITIALIZED) || !data.getBoolean(KEY_ACTIVE)) {
            return;
        }
        if (event.getSource().is(DamageTypes.GENERIC_KILL)) {
            return;
        }
        if (data.getFloat(KEY_TRUE) <= 0.0F) {
            return;
        }

        event.setCanceled(true);
        breakGuard(apostle);
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Apostle apostle)) {
            return;
        }

        CompoundTag data = apostle.getPersistentData();
        if (data.getBoolean(KEY_INITIALIZED) && data.getBoolean(KEY_ACTIVE)) {
            event.setCanceled(true);
        }
    }
}
