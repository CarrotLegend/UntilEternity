package com.carrot123.until_eternity.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * 奥库瑞姆攻击附带的“强改血”部分：参考 entropy 的 trueDamage 写法，
 * 直接改目标血量，绕过护甲/抗性/伤害吸收，额外扣除目标最大生命的 7%。
 */
final class OcureamTrueDamage {
    /** 攻击附带的强改血上限：每次最多 1000 点。 */
    static final float MAX_HEALTH_DAMAGE = 250.0F;

    private OcureamTrueDamage() {
    }

    static void apply(OcureamEntity boss, LivingEntity target) {
        if (target.level().isClientSide || !target.isAlive()) {
            return;
        }
        DamageSource source = target.damageSources().mobAttack(boss);
        target.invulnerableTime = 0;
        target.setAbsorptionAmount(0.0F);
        target.hurtTime = 10;
        float remaining = target.getHealth() - MAX_HEALTH_DAMAGE;
        if (remaining <= 0.0F) {
            target.setHealth(0.0F);
            target.die(source);
        } else {
            target.setHealth(remaining);
        }
    }
}
