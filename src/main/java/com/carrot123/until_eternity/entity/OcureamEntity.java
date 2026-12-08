package com.carrot123.until_eternity.entity;

import com.carrot123.until_eternity.combat.TrueChefsKnifeAbsoluteDamageContext;
import com.carrot123.until_eternity.registry.ModEntities;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;
import org.mesdag.particlestorm.data.molang.MolangExp;
import org.mesdag.particlestorm.network.EmitterCreationPacketS2C;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.*;

public class OcureamEntity extends Monster implements GeoEntity {
    /** Invisible style marker so the client can recognise this boss's bar and draw the custom texture. */
    public static final String BOSS_BAR_MARKER = "until_eternity:ocuream";
    /** Debug switch: stand still and loop attack6 forever. */
    public static final boolean ALWAYS_PLAY_ATTACK6 = false;
    private static final RawAnimation ATTACK6_LOOP_ANIMATION = RawAnimation.begin().thenLoop("attack6");
    /** Current attack6 clip length (2.6 s) in ticks, used to line the debug rain up with the loop. */
    private static final int ATTACK6_LOOP_TICKS = 52;
    /** attack6 impact is at 1.375 s; the first integer server tick before that is 27. */
    private static final int SKYFALL_RAIN_TICK = 27;
    private static final String ATTACK_CONTROLLER = "attack";
    private static final String DEATH_ANIMATION = "death";
    private static final int HURT_COOLDOWN = 40;
    /** Chase leap: damage = target max health * 40%. */
    private static final double LEAP_DAMAGE_RATIO = 0.1D;
    /** Chase leap cooldown. */
    private static final int LEAP_COOLDOWN_TICKS = 200;
    /** Each phase is a separate 10,000,000 HP pool. */
    private static final double PHASE_HEALTH = 10_000_000.0D;
    /** Phase two opens with 15 seconds of invulnerability. */
    private static final int PHASE_TWO_SHIELD_TICKS = 15 * 20;
    /** Length of the expanding flame ring on the phase one -> two transition. */
    private static final int PHASE_TRANSITION_TICKS = 30;
    /** Only the first 5.6 s of the 10 s death clip are visible; the model is gone after that. */
    private static final int DEATH_TICKS = 112;

    private static final double ROUND_RADIUS = 2.25D;
    private static final double SKYFALL_RADIUS = 4.0D;

    // Impact ticks taken from the attack animations.
    private static final int SLASH_HIT_TICK = 12;
    private static final double SLASH_HIT_RADIUS = 0.75D;
    private static final int SPIN_FIRST_HIT_TICK = 10;
    private static final int SPIN_LAST_HIT_TICK = 19;
    private static final int JUMP_SLASH_FIRST_HIT_TICK = 23;
    private static final int JUMP_SLASH_LAST_HIT_TICK = 25;
    private static final int SLAM_FIRST_HIT_TICK = 15;
    private static final int SLAM_LAST_HIT_TICK = 16;
    private static final int DASH_HIT_TICK = 12;
    private static final double DASH_HIT_RADIUS = 0.9D;
    private static final int GREAT_SPIN_FIRST_HIT_TICK = 12;
    private static final int GREAT_SPIN_LAST_HIT_TICK = 25;
    /** The attack5 clip brings the spear down right after the sweep; hit at that moment, not 1.9 s. */
    private static final int GREAT_SPIN_FINAL_FIRST_TICK = 26;
    private static final int GREAT_SPIN_FINAL_LAST_TICK = 30;
    /** Final chop: a forward fan, 120 degrees wide and 8 blocks deep. */
    private static final double GREAT_SPIN_FINAL_RADIUS = 8.0D;
    private static final double GREAT_SPIN_FINAL_ANGLE = 120.0D;
    /**
     * Falling-halberd rain: 2 launches per tick for 2 s (the original ji1 effect spawned 40/s for
     * 2 s inside a 3-block sphere). Each launch is one client particle; the server keeps its landing
     * point and applies the real hit there.
     */
    private static final int FALLING_JI_PER_TICK = 2;
    private static final int FALLING_JI_RAIN_TICKS = 40;
    private static final int FALLING_JI_FALL_TICKS = 10;
    private static final double FALLING_JI_HIT_RADIUS = 4.0D;
    /** The original ji1 particles spread up to 40 blocks out from the boss. */
    private static final double FALLING_JI_SPREAD = 40.0D;
    private static final ResourceLocation JI1_EFFECT =
            ResourceLocation.fromNamespaceAndPath("until_eternity", "ji1");
    /**
     * attack6's existing round particle is keyed at 1.25 s (tick 25) and expands to a ~7-9 block
     * billboard, so the landing AoE uses that same 4.5-block radius at the same tick. No extra
     * particle is spawned; the animation already plays it.
     */
    private static final int SKYFALL_LANDING_TICK = 25;
    private static final double SKYFALL_LANDING_RADIUS = 4.5D;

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
    private static final EntityDataAccessor<Boolean> SHIELDED =
            SynchedEntityData.defineId(OcureamEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DASHING =
            SynchedEntityData.defineId(OcureamEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DYING =
            SynchedEntityData.defineId(OcureamEntity.class, EntityDataSerializers.BOOLEAN);

    /**
     * Animation mapping:
     * attack  = descending slash, attack1 = spin, attack2 = jump slash, attack3 = ground slam,
     * attack4 = dash, attack5 = great spin, attack6 = sky-fall halberd.
     */
    private enum Attack {
        SLASH("attack", 30, false),
        SPIN("attack1", 28, false),
        JUMP_SLASH("attack2", 37, false),
        MIRAGE("attack2", 37, true),
        GROUND_SLAM("attack3", 34, true),
        DASH("attack4", 42, true),
        GREAT_SPIN("attack5", 66, true),
        SKYFALL("attack6", 80, true);

        private final String animation;
        private final int duration;
        private final boolean skill;

        Attack(String animation, int duration, boolean skill) {
            this.animation = animation;
            this.duration = duration;
            this.skill = skill;
        }

        private OcureamSpearTrajectory trajectory() {
            return OcureamSpearTrajectory.get(animation);
        }

        private boolean isSkill() {
            return skill;
        }
    }

    private static final Attack[] PHASE_ONE_SKILLS = {
            Attack.DASH, Attack.GROUND_SLAM, Attack.GREAT_SPIN, Attack.MIRAGE
    };
    private static final Attack[] PHASE_TWO_SKILLS = {
            Attack.GROUND_SLAM, Attack.GREAT_SPIN, Attack.SKYFALL, Attack.MIRAGE
    };

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> struckTargets = new HashSet<>();
    /** Upcoming attacks; the first two of each cycle are the basic loop, then the random skill(s). */
    private final Deque<Attack> plannedAttacks = new ArrayDeque<>();
    private Attack attack;
    private float attackYaw;
    private int cycleStep;
    private int attackTick;
    private int recoveryTicks;
    private long hurtCooldownUntil;
    private long leapCooldownUntil;
    private boolean afterimage;
    private int afterimageTicks;
    private double healthRemainder;
    private int phaseTwoShieldTicks;
    private int phaseTransitionTicks;
    private boolean dying;
    private boolean deathFinished;
    private int deathTicks;
    private DamageSource deathSource;
    private boolean loopingAttack6;
    private int debugAttackTimer;
    private int fallingJiRainTicks;
    private final List<FallingJi> fallingJis = new ArrayList<>();
    private final ServerBossEvent bossBar = new ServerBossEvent(
            bossBarName(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);

    /** One scheduled falling halberd: where it will hit and when. */
    private record FallingJi(Vec3 pos, int landTick) {
    }

    public OcureamEntity(EntityType<? extends OcureamEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        if (getMaxHealth() < OcureamHealthLimit.MINIMUM_CAP) {
            ((OcureamHealthLimit) health).untilEternity$enableOcureamHealthLimit();
        }
        OcureamGuard.pushBypass();
        try {
            setHealth(getMaxHealth());
        } finally {
            OcureamGuard.popBypass();
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, PHASE_HEALTH)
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
        entityData.define(SHIELDED, false);
        entityData.define(DASHING, false);
        entityData.define(DYING, false);
    }

    public boolean isAttackAnimating() {
        return entityData.get(ATTACKING);
    }

    public boolean isSecondPhase() {
        return entityData.get(SECOND_PHASE);
    }

    public boolean isShielded() {
        return entityData.get(SHIELDED);
    }

    public boolean isDashing() {
        return entityData.get(DASHING);
    }

    public boolean isDying() {
        return entityData.get(DYING);
    }

    public static boolean isOcureamBossBar(Component name) {
        return BOSS_BAR_MARKER.equals(name.getStyle().getInsertion())
                || name.getString().equals(Component.translatable("entity.until_eternity.ocuream").getString());
    }

    private Component bossBarName() {
        return getDisplayName().copy().withStyle(Style.EMPTY.withInsertion(BOSS_BAR_MARKER));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        if (afterimage) {
            return;
        }
        super.startSeenByPlayer(player);
        if (!dying) {
            bossBar.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (!afterimage) {
            bossBar.removePlayer(player);
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!afterimage && !OcureamGuard.isBypassed()
                && !level().isClientSide
                && !dying
                && (reason == Entity.RemovalReason.KILLED || reason == Entity.RemovalReason.DISCARDED)) {
            return;
        }
        bossBar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void tick() {
        if (afterimage) {
            super.tick();
            if (!level().isClientSide) {
                tickAfterimage();
            }
            return;
        }
        super.tick();
        if (!level().isClientSide) {
            enforceHealthIntegrity();
            if (phaseTransitionTicks > 0) {
                spawnPhaseRing();
                phaseTransitionTicks--;
            }
            if (phaseTwoShieldTicks > 0) {
                phaseTwoShieldTicks--;
            }
            if (dying && !deathFinished) {
                deathTicks++;
                if (deathTicks >= DEATH_TICKS) {
                    finishDeath();
                }
            }
            if (!dying) {
                tryLeapChase();
                if (ALWAYS_PLAY_ATTACK6) {
                    if (!loopingAttack6) {
                        loopingAttack6 = true;
                        if (attack != null) {
                            clearAttack();
                        }
                        entityData.set(ATTACK_YAW, getYRot());
                        entityData.set(ATTACKING, true);
                        debugAttackTimer = 0;
                    } else {
                        debugAttackTimer++;
                    }
                    if (debugAttackTimer % ATTACK6_LOOP_TICKS == SKYFALL_RAIN_TICK) {
                        startFallingJiRain();
                    }
                    if (debugAttackTimer % ATTACK6_LOOP_TICKS == SKYFALL_LANDING_TICK) {
                        skyfallLanding();
                    }
                    entityData.set(ATTACKING, true);
                    getNavigation().stop();
                } else if (loopingAttack6) {
                    loopingAttack6 = false;
                    entityData.set(ATTACKING, false);
                }
                tickFallingJis();
                bossBar.setName(bossBarName());
                bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
            }
            entityData.set(SHIELDED, isShieldedNow());
            entityData.set(DASHING, !dying && attack == Attack.DASH);
            entityData.set(DYING, dying);
        }
        if (isAlive() && isAttackAnimating()) {
            float yaw = entityData.get(ATTACK_YAW);
            setYBodyRot(yaw);
            yBodyRotO = yaw;
        }
    }

    /** 金身: invulnerable while a skill is being released, during the phase two opening, or dying. */
    private boolean isShieldedNow() {
        return !dying && (phaseTwoShieldTicks > 0 || attack != null && attack.isSkill());
    }

    private boolean isInvulnerableNow() {
        return dying || isShieldedNow();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("OcureamSecondPhase", isSecondPhase());
        tag.putInt("OcureamCycleStep", cycleStep);
        tag.putInt("OcureamPhaseTwoShieldTicks", phaseTwoShieldTicks);
        tag.putBoolean("OcureamDying", dying);
        tag.putInt("OcureamDeathTicks", deathTicks);
        tag.putDouble("OcureamHealthRemainder", healthRemainder);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        OcureamGuard.pushBypass();
        try {
            super.readAdditionalSaveData(tag);
        } finally {
            OcureamGuard.popBypass();
        }
        entityData.set(SECOND_PHASE, tag.getBoolean("OcureamSecondPhase"));
        cycleStep = Math.floorMod(tag.getInt("OcureamCycleStep"), 2);
        phaseTwoShieldTicks = Math.max(0, tag.getInt("OcureamPhaseTwoShieldTicks"));
        plannedAttacks.clear();
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        if (!tag.contains("OcureamCycleStep") && health.getBaseValue() == 40.0D) {
            float fraction = tag.contains("Health", Tag.TAG_ANY_NUMERIC)
                    ? Math.max(0.0F, Math.min(1.0F, tag.getFloat("Health") / 40.0F)) : 1.0F;
            health.setBaseValue(PHASE_HEALTH);
            OcureamGuard.pushBypass();
            try {
                setHealth(getMaxHealth() * fraction);
            } finally {
                OcureamGuard.popBypass();
            }
        }
        if (isSecondPhase()) {
            applySecondPhaseAttributes();
        }
        dying = tag.getBoolean("OcureamDying");
        deathTicks = Math.max(0, tag.getInt("OcureamDeathTicks"));
        deathFinished = false;
        if (dying) {
            entityData.set(DYING, true);
            entityData.set(SHIELDED, false);
            OcureamGuard.pushBypass();
            try {
                setHealth(1.0F);
            } finally {
                OcureamGuard.popBypass();
            }
            setNoAi(true);
            triggerAnim(ATTACK_CONTROLLER, DEATH_ANIMATION);
        }
        double savedRemainder = tag.getDouble("OcureamHealthRemainder");
        if (getHealth() > 0 && Double.isFinite(savedRemainder)
                && Math.abs(savedRemainder) <= Math.ulp(getHealth()) / 2.0D) {
            healthRemainder = savedRemainder;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (afterimage) {
            return false;
        }
        if (level().isClientSide || source.is(DamageTypes.GENERIC_KILL)) {
            return super.hurt(source, amount);
        }
        if (isInvulnerableNow()) {
            return false;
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
        if (!level().isClientSide && !source.is(DamageTypes.GENERIC_KILL)) {
            if (isInvulnerableNow()) {
                return;
            }
            float finalDamage = TrueChefsKnifeAbsoluteDamageContext.isActiveFor(this)
                    ? OcureamDefense.mitigateTrueChefsKnife(amount, getMaxHealth())
                    : OcureamDefense.mitigate(amount, isSecondPhase());
            if (finalDamage > 0.0F) {
                applyFinalDamage(source, finalDamage);
            }
            return;
        }
        super.actuallyHurt(source, amount);
    }

    @Override
    public void setHealth(float health) {
        if (!OcureamGuard.isBypassed() && level() != null && !level().isClientSide) {
            return;
        }
        if (health != getHealth() || health >= getMaxHealth()) {
            healthRemainder = 0.0D;
        }
        super.setHealth(health);
    }

    @Override
    public void die(DamageSource source) {
        if (!OcureamGuard.isBypassed() && level() != null && !level().isClientSide) {
            return;
        }
        super.die(source);
    }

    @Override
    public void kill() {
        if (!OcureamGuard.isBypassed()) {
            return;
        }
        super.kill();
    }

    @Override
    public void heal(float amount) {
        if (!OcureamGuard.isBypassed()) {
            return;
        }
        super.heal(amount);
    }

    @Override
    public void checkDespawn() {
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    public boolean applyFinalDamage(DamageSource source, float damage) {
        if (level().isClientSide || source.is(DamageTypes.GENERIC_KILL)
                || !Float.isFinite(damage) || damage <= 0.0F) {
            return false;
        }
        if (isInvulnerableNow()) {
            return true;
        }
        damage = Math.min(damage, 60_00000.0F);
        damage = Math.min(damage, OcureamDefense.MAX_DAMAGE);
        double remaining = (double) getHealth() + healthRemainder - damage;
        hurtCooldownUntil = level().getGameTime() + HURT_COOLDOWN;
        if (remaining <= 0.0D) {
            if (!isSecondPhase()) {
                enterSecondPhase();
            } else {
                startDeath(source);
            }
            return true;
        }
        float displayed = (float) Math.max(0.0D, remaining);
        super.setHealth(displayed);
        healthRemainder = displayed > 0.0F ? remaining - displayed : 0.0D;
        return true;
    }

    private void enterSecondPhase() {
        if (isSecondPhase()) {
            return;
        }
        entityData.set(SECOND_PHASE, true);
        applySecondPhaseAttributes();
        healthRemainder = 0.0D;
        OcureamGuard.pushBypass();
        try {
            setHealth(getMaxHealth());
        } finally {
            OcureamGuard.popBypass();
        }
        phaseTwoShieldTicks = PHASE_TWO_SHIELD_TICKS;
        phaseTransitionTicks = PHASE_TRANSITION_TICKS;
        clearAttack();
        plannedAttacks.clear();
        cycleStep = 0;
        getNavigation().stop();
        entityData.set(SHIELDED, true);
    }

    private void startDeath(DamageSource source) {
        if (dying) {
            return;
        }
        dying = true;
        deathTicks = 0;
        deathFinished = false;
        deathSource = source;
        phaseTwoShieldTicks = 0;
        phaseTransitionTicks = 0;
        bossBar.removeAllPlayers();
        clearAttack();
        plannedAttacks.clear();
        cycleStep = 0;
        recoveryTicks = 0;
        setTarget(null);
        setNoAi(true);
        getNavigation().stop();
        healthRemainder = 0.0D;
        super.setHealth(1.0F);
        entityData.set(DYING, true);
        entityData.set(SHIELDED, false);
        entityData.set(DASHING, false);
        triggerAnim(ATTACK_CONTROLLER, DEATH_ANIMATION);
    }

    private void finishDeath() {
        deathFinished = true;
        DamageSource source = deathSource != null ? deathSource : damageSources().genericKill();
        // isDeadOrDying() only looks at health, and tickDeath() (which removes the entity after
        // 20 ticks) is only called while it is true. super.die() alone leaves health at 1, so the
        // corpse would stay around forever once the death clip ended.
        OcureamGuard.pushBypass();
        try {
            setHealth(0.0F);
            super.die(source);
        } finally {
            OcureamGuard.popBypass();
        }
    }


    /**
     * 调试棒的终焉收束：跳过阶段，直接进入死亡演出。
     */
    public void forceKill(DamageSource source) {
        if (level().isClientSide || isRemoved()) {
            return;
        }
        if (!isSecondPhase()) {
            enterSecondPhase();
        }
        startDeath(source != null ? source : damageSources().genericKill());
    }

    private void spawnPhaseRing() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        int elapsed = PHASE_TRANSITION_TICKS - phaseTransitionTicks;
        double radius = 0.6D + elapsed * 0.12D;
        for (int i = 0; i < 32; i++) {
            double angle = i * (Math.PI * 2.0D / 32.0D);
            double x = getX() + Math.cos(angle) * radius;
            double z = getZ() + Math.sin(angle) * radius;
            server.sendParticles(ParticleTypes.FLAME, x, getY() + 0.25D, z, 1, 0.0D, 0.06D, 0.0D, 0.015D);
            if ((i & 1) == 0) {
                server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, getY() + 0.5D, z, 1, 0.0D, 0.08D, 0.0D, 0.01D);
            }
        }
        if (elapsed == 0) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.0D, getZ(),
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.0D, getZ(),
                    16, 1.0D, 0.5D, 1.0D, 0.03D);
        }
    }

    private void applySecondPhaseAttributes() {
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(19.0D);
        getAttribute(Attributes.ARMOR).setBaseValue(12.0D);
    }

    private void enforceHealthIntegrity() {
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        if (health == null) {
            return;
        }
        if (Math.abs(health.getBaseValue() - 1.0E7) > 1.0E-6) {
            health.setBaseValue(1.0E7);
        }
        if (!health.getModifiers().isEmpty()) {
            for (AttributeModifier modifier : new ArrayList<>(health.getModifiers())) {
                health.removeModifier(modifier);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (recoveryTicks > 0) {
            recoveryTicks--;
        }
        if (dying) {
            getNavigation().stop();
            return;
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
            strikeCurrentAttack();
            if (attack == null || !isAlive()) {
                return;
            }
        }
        if (attackTick >= attack.duration) {
            clearAttack();
        }
    }

    private void clearAttack() {
        attack = null;
        attackTick = 0;
        struckTargets.clear();
        fallingJis.clear();
        fallingJiRainTicks = 0;
        recoveryTicks = 10;
        entityData.set(ATTACKING, false);
        entityData.set(DASHING, false);
        entityData.set(SHIELDED, isShieldedNow());
    }

    /**
     * The attack animations are performed in model space: the boss's body keeps standing where it
     * is while the model lunges, spins or leaps. The baked spear trajectory only describes the
     * spear itself, so the impact area of each move is rebuilt here from what its animation does.
     */
    private void strikeCurrentAttack() {
        switch (attack) {
            case SLASH -> {
                if (attackTick == SLASH_HIT_TICK) {
                    strikeAlongLine(attack.trajectory().reach(), SLASH_HIT_RADIUS);
                }
            }
            case SPIN -> {
                if (attackTick >= SPIN_FIRST_HIT_TICK && attackTick <= SPIN_LAST_HIT_TICK) {
                    strikeAround(attack.trajectory().reach());
                }
            }
            case JUMP_SLASH -> {
                if (attackTick >= JUMP_SLASH_FIRST_HIT_TICK && attackTick <= JUMP_SLASH_LAST_HIT_TICK) {
                    strikeAround(attack.trajectory().reach());
                }
            }
            case GROUND_SLAM -> {
                if (attackTick >= SLAM_FIRST_HIT_TICK && attackTick <= SLAM_LAST_HIT_TICK) {
                    strikeAround(ROUND_RADIUS);
                }
            }
            case DASH -> {
                if (attackTick == DASH_HIT_TICK) {
                    strikeAlongLine(attack.trajectory().reach(), DASH_HIT_RADIUS);
                }
            }
            case GREAT_SPIN -> {
                if (attackTick >= GREAT_SPIN_FIRST_HIT_TICK && attackTick <= GREAT_SPIN_LAST_HIT_TICK) {
                    // 近身：长枪本身扫过 boss 周围（jih 平面从 ~4 格外开始，内圈靠这里补）
                    strikeAround(attack.trajectory().reach());
                    // 外圈：locator4 上 jih 粒子的 20x20 平面扫掠（见 OcureamJihSweep）
                    for (LivingEntity hit : OcureamJihSweep.get("attack5").findHits(this, attackTick, attackYaw, struckTargets)) {
                        if (attack == null || !isAlive()) {
                            return;
                        }
                        if (struckTargets.add(hit.getUUID())) {
                            strike(hit);
                        }
                    }
                }
                if (attackTick >= GREAT_SPIN_FINAL_FIRST_TICK && attackTick <= GREAT_SPIN_FINAL_LAST_TICK) {
                    // 收尾竖劈：横扫结束后枪尖向前下方落下，沿正前方做一次独立判定。
                    if (attackTick == GREAT_SPIN_FINAL_FIRST_TICK) {
                        struckTargets.clear();
                    }
                    strikeInSector(GREAT_SPIN_FINAL_RADIUS, GREAT_SPIN_FINAL_ANGLE);
                }
            }
            case SKYFALL -> {
                if (attackTick == SKYFALL_RAIN_TICK) {
                    startFallingJiRain();
                }
                if (attackTick == SKYFALL_LANDING_TICK) {
                    skyfallLanding();
                }
            }
            case MIRAGE -> {
                if (attackTick == 1) {
                    spawnMirageAfterimages();
                }
            }
        }
    }

    /** Hits everything along the forward line the boss lunges down (SLASH / DASH). */
    private void strikeAlongLine(double length, double radius) {
        Vec3 direction = Vec3.directionFromRotation(0.0F, attackYaw);
        Vec3 start = position().add(0.0D, getBbHeight() * 0.5D, 0.0D);
        Vec3 end = start.add(direction.scale(length));
        AABB search = new AABB(start, end).inflate(radius + 1.0D);
        for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, search, this::canHit)) {
            if (attack == null || !isAlive()) {
                return;
            }
            AABB box = hit.getBoundingBox().inflate(radius);
            if ((box.contains(start) || box.clip(start, end).isPresent())
                    && struckTargets.add(hit.getUUID())) {
                strike(hit);
            }
        }
    }

    /** Hits everything inside a forward fan (GREAT_SPIN final chop). */
    private void strikeInSector(double radius, double angleDegrees) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, attackYaw);
        double minDot = Math.cos(angleDegrees * 0.5D * Mth.DEG_TO_RAD);
        AABB search = new AABB(getX() - radius, getY() - 1.0D, getZ() - radius,
                getX() + radius, getY() + getBbHeight(), getZ() + radius);
        for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, search, this::canHit)) {
            if (attack == null || !isAlive()) {
                return;
            }
            Vec3 to = hit.position().subtract(position());
            double horizontal = Math.sqrt(to.x * to.x + to.z * to.z);
            if (horizontal > radius) {
                continue;
            }
            if (horizontal < 1.0E-4D) {
                if (struckTargets.add(hit.getUUID())) {
                    hit.invulnerableTime = 0;
                    strike(hit);
                }
                continue;
            }
            double dot = (to.x * forward.x + to.z * forward.z) / horizontal;
            if (dot >= minDot && struckTargets.add(hit.getUUID())) {
                // The chop is its own hit; do not let the sweep's i-frames swallow it.
                hit.invulnerableTime = 0;
                strike(hit);
            }
        }
    }

    /** Hits everything around the boss (SPIN / JUMP_SLASH / GROUND_SLAM / GREAT_SPIN). */
    private void strikeAround(double radius) {
        strikeAround(position(), radius);
    }

    /** Hits everything around a fixed point. */
    private void strikeAround(Vec3 center, double radius) {
        AABB search = new AABB(center.x - radius, getY() - 1.0D, center.z - radius,
                center.x + radius, getY() + getBbHeight(), center.z + radius);
        for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, search, this::canHit)) {
            if (attack == null || !isAlive()) {
                return;
            }
            AABB box = hit.getBoundingBox();
            double dx = center.x - Mth.clamp(center.x, box.minX, box.maxX);
            double dz = center.z - Mth.clamp(center.z, box.minZ, box.maxZ);
            if (dx * dx + dz * dz <= radius * radius && struckTargets.add(hit.getUUID())) {
                strike(hit);
            }
        }
    }

    /** Starts the 2 s halberd rain; launches and damage are spread over the following ticks. */
    private void startFallingJiRain() {
        fallingJiRainTicks = FALLING_JI_RAIN_TICKS;
        fallingJis.clear();
        struckTargets.clear();
    }

    private void launchFallingJi() {
        if (level().isClientSide) {
            return;
        }
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double distance = Math.sqrt(random.nextDouble()) * FALLING_JI_SPREAD;
        Vec3 pos = position().add(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
        fallingJis.add(new FallingJi(pos, tickCount + FALLING_JI_FALL_TICKS));
        EmitterCreationPacketS2C.sendToAll(JI1_EFFECT,
                new Vector3f((float) pos.x, (float) pos.y, (float) pos.z),
                MolangExp.EMPTY, null);
    }

    private void tickFallingJis() {
        if (fallingJiRainTicks > 0) {
            for (int i = 0; i < FALLING_JI_PER_TICK; i++) {
                launchFallingJi();
            }
            fallingJiRainTicks--;
        }
        if (fallingJis.isEmpty()) {
            return;
        }
        Iterator<FallingJi> iterator = fallingJis.iterator();
        while (iterator.hasNext()) {
            FallingJi ji = iterator.next();
            if (tickCount >= ji.landTick()) {
                iterator.remove();
                damageAround(ji.pos(), FALLING_JI_HIT_RADIUS);
            }
        }
    }

    /** attack6 landing: one AoE hit matching the range of the animation's existing round particle. */
    private void skyfallLanding() {
        struckTargets.clear();
        damageAround(position(), SKYFALL_LANDING_RADIUS);
    }

    /** Damage at a recorded landing point; independent of the currently running attack. */
    private void damageAround(Vec3 center, double radius) {
        AABB search = new AABB(center.x - radius, getY() - 1.0D, center.z - radius,
                center.x + radius, getY() + getBbHeight(), center.z + radius);
        for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, search, this::canHit)) {
            if (!isAlive()) {
                return;
            }
            AABB box = hit.getBoundingBox();
            double dx = center.x - Mth.clamp(center.x, box.minX, box.maxX);
            double dz = center.z - Mth.clamp(center.z, box.minZ, box.maxZ);
            if (dx * dx + dz * dz <= radius * radius && struckTargets.add(hit.getUUID())) {
                strike(hit);
            }
        }
    }

    private boolean canHit(LivingEntity target) {
        return target != this && target.isAlive() && canAttack(target) && !isAlliedTo(target)
                && !struckTargets.contains(target.getUUID())
                && !(target instanceof Player player && (player.isCreative() || player.isSpectator()))
                && getSensing().hasLineOfSight(target);
    }

    /**
     * 玩家快要离开仇恨/跟随范围时，跳劈瞬移到玩家头顶并造成其最大生命 40% 的伤害。
     * 目标丢失后会扫描附近玩家，避免玩家跑出 FOLLOW_RANGE 后永远不触发。
     */
    private void tryLeapChase() {
        if (recoveryTicks > 0 || phaseTransitionTicks > 0) {
            return;
        }
        Player player = findLeapTarget();
        if (player == null) {
            return;
        }
        if (getTarget() != player) {
            setTarget(player);
        }
        double followRange = getAttributeValue(Attributes.FOLLOW_RANGE);
        double trigger = Math.max(12.0D, followRange - 6.0D);
        if (distanceToSqr(player) < trigger * trigger) {
            return;
        }
        long now = level().getGameTime();
        if (now < leapCooldownUntil) {
            return;
        }
        if (attack != null) {
            clearAttack();
        }
        leapCooldownUntil = now + LEAP_COOLDOWN_TICKS;
        startLeapChase(player);
    }

    private Player findLeapTarget() {
        if (getTarget() instanceof Player target && isValidLeapTarget(target)) {
            return target;
        }
        double range = getAttributeValue(Attributes.FOLLOW_RANGE) + 32.0D;
        Player nearest = level().getNearestPlayer(this, range);
        return nearest != null && isValidLeapTarget(nearest) ? nearest : null;
    }

    private boolean isValidLeapTarget(Player player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator() && canAttack(player);
    }

    private void startLeapChase(Player target) {
        attack = Attack.JUMP_SLASH;
        attackYaw = (float) (Math.toDegrees(Math.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90.0D);
        attackTick = 0;
        struckTargets.clear();
        struckTargets.add(target.getUUID());
        recoveryTicks = 0;
        entityData.set(ATTACK_YAW, attackYaw);
        entityData.set(ATTACKING, true);
        entityData.set(DASHING, false);
        entityData.set(SHIELDED, isShieldedNow());
        triggerAnim(ATTACK_CONTROLLER, Attack.JUMP_SLASH.animation);
        getNavigation().stop();
        double lift = target.getBbHeight() + 3.0D;
        teleportTo(target.getX(), target.getY() + lift, target.getZ());
        setYRot(attackYaw);
        setDeltaMovement(0.0D, 0.0D, 0.0D);
        applyLeapDamage(target);
    }

    private void applyLeapDamage(Player target) {
        if (level().isClientSide || !target.isAlive()) {
            return;
        }
        float amount = target.getMaxHealth() * (float) LEAP_DAMAGE_RATIO;
        DamageSource source = target.damageSources().mobAttack(this);
        target.invulnerableTime = 0;
        target.setAbsorptionAmount(0.0F);
        target.hurtTime = 10;
        float remaining = target.getHealth() - amount;
        if (remaining <= 0.0F) {
            target.setHealth(0.0F);
            target.die(source);
        } else {
            target.setHealth(remaining);
        }
    }

    private void setAfterimage(boolean afterimage) {
        this.afterimage = afterimage;
    }

    /**
     * 分身斩击：在目标玩家周围的上/下/左/右/前/后六个候选方向中随机取 4 个，
     * 召唤 4 个不可被攻击的奥库瑞姆残影；残影立即突进并在命中后消失。
     */
    private void spawnMirageAfterimages() {
        if (level().isClientSide || !(getTarget() instanceof Player player)) {
            return;
        }
        Vec3[] directions = {
                new Vec3(0.0D, 4.0D, 0.0D),
                new Vec3(0.0D, -2.0D, 0.0D),
                new Vec3(5.0D, 0.0D, 0.0D),
                new Vec3(-5.0D, 0.0D, 0.0D),
                new Vec3(0.0D, 0.0D, 5.0D),
                new Vec3(0.0D, 0.0D, -5.0D)
        };
        List<Vec3> offsets = new ArrayList<>(Arrays.asList(directions));
        Collections.shuffle(offsets, new Random(level().random.nextLong()));
        for (int i = 0; i < 4; i++) {
            Vec3 offset = offsets.get(i);
            OcureamEntity afterimage = new OcureamEntity(ModEntities.OCUREAM.get(), level());
            afterimage.setAfterimage(true);
            afterimage.setPos(player.getX() + offset.x, player.getY() + offset.y, player.getZ() + offset.z);
            afterimage.setTarget(player);
            afterimage.setInvulnerable(true);
            afterimage.setNoAi(true);
            afterimage.setSilent(true);
            afterimage.setNoGravity(true);
            level().addFreshEntity(afterimage);
            afterimage.triggerAnim(ATTACK_CONTROLLER, Attack.DASH.animation);
        }
    }

    private void tickAfterimage() {
        if (afterimageTicks++ > 30) {
            discard();
            return;
        }
        if (!(getTarget() instanceof Player player) || !player.isAlive()) {
            discard();
            return;
        }
        Vec3 targetCenter = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
        Vec3 delta = targetCenter.subtract(position());
        if (delta.lengthSqr() <= 2.25D || afterimageTicks >= 24) {
            applyMirageDamage(player);
            discard();
            return;
        }
        Vec3 step = delta.normalize().scale(1.2D);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
        setYRot((float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0D));
    }

    private void applyMirageDamage(Player target) {
        if (level().isClientSide || !target.isAlive()) {
            return;
        }
        float amount = target.getMaxHealth() * 0.03F;
        DamageSource source = target.damageSources().mobAttack(this);
        target.invulnerableTime = 0;
        target.setAbsorptionAmount(0.0F);
        target.hurtTime = 10;
        float remaining = target.getHealth() - amount;
        if (remaining <= 0.0F) {
            target.setHealth(0.0F);
            target.die(source);
        } else {
            target.setHealth(remaining);
        }
    }

    private void strike(LivingEntity target) {
        boolean hit;
        if (attack != Attack.DASH) {
            hit = doHurtTarget(target);
        } else {
            AttributeInstance damage = getAttribute(Attributes.ATTACK_DAMAGE);
            AttributeModifier modifier = isSecondPhase() ? SECOND_PHASE_SPECIAL_DAMAGE : FIRST_PHASE_SPECIAL_DAMAGE;
            damage.addTransientModifier(modifier);
            try {
                hit = doHurtTarget(target);
            } finally {
                damage.removeModifier(modifier);
            }
        }
        if (hit) {
            // 攻击附带“强改血”：直接扣除目标最大生命的 7%，绕过护甲/抗性/吸收。
            OcureamTrueDamage.apply(this, target);
        }
    }

    private double attackReachSqr(LivingEntity target) {
        Attack next = peekNextAttack();
        double reach = switch (next) {
            case GROUND_SLAM -> ROUND_RADIUS;
            case SKYFALL -> SKYFALL_RADIUS;
            default -> next.trajectory().reach();
        };
        reach += target.getBbWidth() * 0.5D;
        return reach * reach;
    }

    /** Fills the next basic attacks and, after a full cycle, the random skill(s). */
    private void fillNextAttacks() {
        if (!isSecondPhase()) {
            if (cycleStep == 0) {
                plannedAttacks.add(Attack.SLASH);
                cycleStep = 1;
            } else {
                plannedAttacks.add(Attack.SPIN);
                cycleStep = 0;
                plannedAttacks.add(PHASE_ONE_SKILLS[random.nextInt(PHASE_ONE_SKILLS.length)]);
            }
        } else {
            if (cycleStep == 0) {
                plannedAttacks.add(Attack.SPIN);
                cycleStep = 1;
            } else {
                plannedAttacks.add(Attack.JUMP_SLASH);
                cycleStep = 0;
                Attack first = PHASE_TWO_SKILLS[random.nextInt(PHASE_TWO_SKILLS.length)];
                Attack second;
                do {
                    second = PHASE_TWO_SKILLS[random.nextInt(PHASE_TWO_SKILLS.length)];
                } while (second == first);
                plannedAttacks.add(first);
                plannedAttacks.add(second);
            }
        }
    }

    private Attack peekNextAttack() {
        if (plannedAttacks.isEmpty()) {
            fillNextAttacks();
        }
        return plannedAttacks.peekFirst();
    }

    private Attack pollNextAttack() {
        Attack next = peekNextAttack();
        plannedAttacks.pollFirst();
        return next;
    }

    private final class OcureamMeleeGoal extends MeleeAttackGoal {
        private OcureamMeleeGoal() {
            super(OcureamEntity.this, 1.0D, true);
        }

        @Override
        public void tick() {
            if (dying || ALWAYS_PLAY_ATTACK6) {
                getNavigation().stop();
                return;
            }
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
            if (dying || ALWAYS_PLAY_ATTACK6 || attack != null || recoveryTicks > 0
                    || distanceSqr > attackReachSqr(target)
                    || !target.isAlive() || !canAttack(target) || !getSensing().hasLineOfSight(target)) {
                return;
            }
            Attack next = pollNextAttack();
            attack = next;
            attackYaw = (float) (Math.toDegrees(Math.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90.0D);
            struckTargets.clear();
            attackTick = 0;
            entityData.set(ATTACK_YAW, attackYaw);
            entityData.set(ATTACKING, true);
            entityData.set(DASHING, next == Attack.DASH);
            entityData.set(SHIELDED, isShieldedNow());
            getNavigation().stop();
            triggerAnim(ATTACK_CONTROLLER, next.animation);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<OcureamEntity> controller = new AnimationController<>(this, ATTACK_CONTROLLER, 0, state -> {
            if (ALWAYS_PLAY_ATTACK6) {
                // Driven from the state handler instead of a trigger packet so it also plays on
                // entities that no player was tracking when they were first ticked.
                return state.setAndContinue(ATTACK6_LOOP_ANIMATION);
            }
            return PlayState.STOP;
        });
        for (Attack move : Attack.values()) {
            controller.triggerableAnim(move.animation, RawAnimation.begin().thenPlayAndHold(move.animation));
        }
        controller.triggerableAnim(DEATH_ANIMATION, RawAnimation.begin().thenPlayAndHold(DEATH_ANIMATION));
        controllers.add(controller);
    }

    @Override
    public double getBoneResetTime() {
        return 0;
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
