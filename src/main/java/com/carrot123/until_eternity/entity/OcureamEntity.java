package com.carrot123.until_eternity.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class OcureamEntity extends Monster implements GeoEntity {
    private static final String ATTACK_CONTROLLER = "attack";
    private static final int HURT_COOLDOWN = 1800;
    private static final double ROUND_RADIUS = 2.25D;
    private static final AttributeModifier FIRST_PHASE_SPECIAL_DAMAGE = new AttributeModifier(
            UUID.fromString("e74d5615-116e-4e63-bf37-e622b9aac6b8"), "Ocuream special attack",
            6.0D, AttributeModifier.Operation.ADDITION);
    private static final AttributeModifier SECOND_PHASE_SPECIAL_DAMAGE = new AttributeModifier(
            FIRST_PHASE_SPECIAL_DAMAGE.getId(), "Ocuream special attack", 2.0D, AttributeModifier.Operation.ADDITION);
    private static final EntityDataAccessor<Boolean> ATTACKING =
            SynchedEntityData.defineId(OcureamEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> ATTACK_YAW =
            SynchedEntityData.defineId(OcureamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SECOND_PHASE =
            SynchedEntityData.defineId(OcureamEntity.class, EntityDataSerializers.BOOLEAN);

    private enum Attack {
        THRUST("attack", 30),
        SWEEP("attack1", 28),
        DESCENDING_STRIKE("attack2", 37),
        ROUND_STRIKE("attack3", 34),
        COMBINATION("attack4", 42);

        private final String animation;
        private final int duration;

        Attack(String animation, int duration) {
            this.animation = animation;
            this.duration = duration;
        }

        private OcureamSpearTrajectory trajectory() {
            return OcureamSpearTrajectory.get(animation);
        }
    }

    private static final Attack[] ATTACK_SEQUENCE = {
            Attack.THRUST, Attack.SWEEP, Attack.THRUST, Attack.SWEEP, Attack.COMBINATION
    };
    private static final Attack[] SECOND_PHASE_NORMAL_ATTACKS = {
            Attack.THRUST, Attack.SWEEP, Attack.DESCENDING_STRIKE
    };

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> struckTargets = new HashSet<>();
    private Attack attack;
    private Attack pendingAttack;
    private Vec3 lastAttackOrigin;
    private float attackYaw;
    private int nextAttack;
    private int attackTick;
    private int recoveryTicks;
    private long hurtCooldownUntil;
    private double healthRemainder;

    public OcureamEntity(EntityType<? extends OcureamEntity> type, Level level) {
        super(type, level);
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        if (getMaxHealth() < OcureamHealthLimit.MINIMUM_CAP) {
            ((OcureamHealthLimit) health).untilEternity$enableOcureamHealthLimit();
        }
        setHealth(getMaxHealth());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, OcureamHealthLimit.MINIMUM_CAP)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OcureamMeleeGoal());
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ATTACKING, false);
        entityData.define(ATTACK_YAW, 0.0F);
        entityData.define(SECOND_PHASE, false);
    }

    public boolean isAttackAnimating() {
        return entityData.get(ATTACKING);
    }

    public boolean isSecondPhase() {
        return entityData.get(SECOND_PHASE);
    }

    @Override
    public void tick() {
        super.tick();
        if (isAlive() && isAttackAnimating()) {
            float yaw = entityData.get(ATTACK_YAW);
            setYBodyRot(yaw);
            yBodyRotO = yaw;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("OcureamNextAttack", nextAttack);
        tag.putBoolean("OcureamSecondPhase", isSecondPhase());
        tag.putDouble("OcureamHealthRemainder", healthRemainder);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SECOND_PHASE, tag.getBoolean("OcureamSecondPhase"));
        nextAttack = Math.floorMod(tag.getInt("OcureamNextAttack"),
                isSecondPhase() ? SECOND_PHASE_NORMAL_ATTACKS.length + 1 : ATTACK_SEQUENCE.length);
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        if (!tag.contains("OcureamNextAttack") && health.getBaseValue() == 40.0D) {
            float fraction = tag.contains("Health", Tag.TAG_ANY_NUMERIC)
                    ? Math.max(0.0F, Math.min(1.0F, tag.getFloat("Health") / 40.0F)) : 1.0F;
            health.setBaseValue(OcureamHealthLimit.MINIMUM_CAP);
            setHealth(getMaxHealth() * fraction);
        }
        if (isSecondPhase()) {
            applySecondPhaseAttributes();
        }
        double savedRemainder = tag.getDouble("OcureamHealthRemainder");
        if (getHealth() > 0 && Double.isFinite(savedRemainder)
                && Math.abs(savedRemainder) <= Math.ulp(getHealth()) / 2.0D) {
            healthRemainder = savedRemainder;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.is(DamageTypes.GENERIC_KILL)) {
            return super.hurt(source, amount);
        }
        if (!Float.isFinite(amount) || amount <= 0.0F || level().getGameTime() < hurtCooldownUntil) {
            return false;
        }
        float before = getHealth();
        boolean accepted = super.hurt(source, amount);
        if (getHealth() < before) {
            hurtCooldownUntil = level().getGameTime() + HURT_COOLDOWN;
        }
        return accepted;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, !level().isClientSide && !source.is(DamageTypes.GENERIC_KILL)
                ? amount * 0.1F : amount);
    }

    @Override
    public void setHealth(float health) {
        if (health != getHealth() || health >= getMaxHealth()) {
            healthRemainder = 0.0D;
        }
        super.setHealth(health);
    }

    public boolean applyFinalDamage(DamageSource source, float damage) {
        if (level().isClientSide || source.is(DamageTypes.GENERIC_KILL)
                || !Float.isFinite(damage) || damage <= 0.0F) {
            return false;
        }
        double remaining = (double) getHealth() + healthRemainder - damage;
        hurtCooldownUntil = level().getGameTime() + HURT_COOLDOWN;
        if (remaining <= 0.0D && !isSecondPhase()) {
            enterSecondPhase();
        } else {
            float displayed = (float) Math.max(0.0D, remaining);
            super.setHealth(displayed);
            healthRemainder = displayed > 0.0F ? remaining - displayed : 0.0D;
        }
        return true;
    }

    private void enterSecondPhase() {
        entityData.set(SECOND_PHASE, true);
        applySecondPhaseAttributes();
        setHealth(getMaxHealth());
        if (attack != null) {
            stopTriggeredAnimation(ATTACK_CONTROLLER, attack.animation);
        }
        clearAttack();
        pendingAttack = null;
        nextAttack = 0;
        getNavigation().stop();
    }

    private void applySecondPhaseAttributes() {
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(19.0D);
        getAttribute(Attributes.ARMOR).setBaseValue(12.0D);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (recoveryTicks > 0) {
            recoveryTicks--;
        }
        if (attack == null) {
            return;
        }
        getNavigation().stop();
        setYRot(attackYaw);
        setYHeadRot(attackYaw);
        setYBodyRot(attackYaw);
        attackTick++;
        if (isAlive()) {
            Attack current = attack;
            Iterable<LivingEntity> hits = current == Attack.ROUND_STRIKE
                    ? findRoundHits()
                    : current.trajectory().findHits(this, attackTick, lastAttackOrigin, attackYaw, struckTargets);
            for (LivingEntity target : hits) {
                if (attack != current || !isAlive()) {
                    return;
                }
                if (target.isAlive() && struckTargets.add(target.getUUID())) {
                    strike(target);
                }
            }
            if (attack != current) {
                return;
            }
        }
        lastAttackOrigin = position();
        if (attackTick >= attack.duration) {
            clearAttack();
        }
    }

    private void clearAttack() {
        attack = null;
        attackTick = 0;
        lastAttackOrigin = null;
        struckTargets.clear();
        recoveryTicks = 10;
        entityData.set(ATTACKING, false);
    }

    private Iterable<LivingEntity> findRoundHits() {
        if (attackTick < 15 || attackTick > 16) {
            return java.util.List.of();
        }
        AABB bounds = new AABB(getX() - ROUND_RADIUS, getY() - 0.5D, getZ() - ROUND_RADIUS,
                getX() + ROUND_RADIUS, getY() + 2.25D, getZ() + ROUND_RADIUS);
        return level().getEntitiesOfClass(LivingEntity.class, bounds, target -> {
            if (target == this || !target.isAlive() || !canAttack(target) || isAlliedTo(target)
                    || struckTargets.contains(target.getUUID())
                    || target instanceof Player player && (player.isCreative() || player.isSpectator())) {
                return false;
            }
            AABB box = target.getBoundingBox();
            double dx = getX() - Mth.clamp(getX(), box.minX, box.maxX);
            double dz = getZ() - Mth.clamp(getZ(), box.minZ, box.maxZ);
            return dx * dx + dz * dz <= ROUND_RADIUS * ROUND_RADIUS && getSensing().hasLineOfSight(target);
        });
    }

    private void strike(LivingEntity target) {
        if (attack != Attack.COMBINATION) {
            doHurtTarget(target);
            return;
        }
        AttributeInstance damage = getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeModifier modifier = isSecondPhase() ? SECOND_PHASE_SPECIAL_DAMAGE : FIRST_PHASE_SPECIAL_DAMAGE;
        damage.addTransientModifier(modifier);
        try {
            doHurtTarget(target);
        } finally {
            damage.removeModifier(modifier);
        }
    }

    private double attackReachSqr(LivingEntity target) {
        Attack next = nextAttack();
        double reach = (next == Attack.ROUND_STRIKE ? ROUND_RADIUS : next.trajectory().reach())
                + target.getBbWidth() * 0.5D;
        return reach * reach;
    }

    private Attack nextAttack() {
        if (!isSecondPhase()) {
            return ATTACK_SEQUENCE[nextAttack];
        }
        if (nextAttack < SECOND_PHASE_NORMAL_ATTACKS.length) {
            return SECOND_PHASE_NORMAL_ATTACKS[nextAttack];
        }
        if (pendingAttack == null) {
            pendingAttack = random.nextBoolean() ? Attack.ROUND_STRIKE : Attack.COMBINATION;
        }
        return pendingAttack;
    }

    private final class OcureamMeleeGoal extends MeleeAttackGoal {
        private OcureamMeleeGoal() {
            super(OcureamEntity.this, 1.0D, true);
        }

        @Override
        public void tick() {
            if (attack != null) {
                getNavigation().stop();
                return;
            }
            super.tick();
            LivingEntity target = getTarget();
            if (target != null && distanceToSqr(target) <= attackReachSqr(target)
                    && getSensing().hasLineOfSight(target)) {
                getNavigation().stop();
            }
        }

        @Override
        protected double getAttackReachSqr(LivingEntity target) {
            return attackReachSqr(target);
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distanceSqr) {
            if (attack != null || recoveryTicks > 0 || distanceSqr > attackReachSqr(target)
                    || !target.isAlive() || !canAttack(target) || !getSensing().hasLineOfSight(target)) {
                return;
            }
            attack = nextAttack();
            nextAttack = (nextAttack + 1) % (isSecondPhase()
                    ? SECOND_PHASE_NORMAL_ATTACKS.length + 1 : ATTACK_SEQUENCE.length);
            pendingAttack = null;
            attackYaw = (float) (Math.toDegrees(Math.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90.0D);
            lastAttackOrigin = position();
            struckTargets.clear();
            attackTick = 0;
            entityData.set(ATTACK_YAW, attackYaw);
            entityData.set(ATTACKING, true);
            getNavigation().stop();
            triggerAnim(ATTACK_CONTROLLER, attack.animation);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<OcureamEntity> controller =
                new AnimationController<>(this, ATTACK_CONTROLLER, 0, state -> PlayState.STOP);
        for (Attack move : Attack.values()) {
            controller.triggerableAnim(move.animation, RawAnimation.begin().thenPlay(move.animation));
        }
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
