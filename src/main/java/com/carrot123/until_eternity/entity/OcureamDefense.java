package com.carrot123.until_eternity.entity;

/**
 * 奥库瑞姆的伤害防线（限伤 + 最大减伤）。
 *
 * <p>结算顺序：
 * <ol>
 *   <li>单次原始伤害先被截断到 {@link #MAX_DAMAGE}（1000 万）；</li>
 *   <li>再套用阶段减伤（阶段一 75%、阶段二 90%）；</li>
 *   <li>但总减伤不允许超过 {@link #MAX_REDUCTION}（70%），即每次攻击至少保留 30% 的原始伤害。</li>
 * </ol>
 * 因此无论哪个阶段、无论什么伤害类型（除非被守卫拦截），每次攻击的最终伤害都是
 * “封顶后原始伤害 × 30%”。
 */
public final class OcureamDefense {
    /** 单次攻击原始伤害上限：1000 万。 */
    public static final float MAX_DAMAGE = 10_000_000.0F;
    /** 最大减伤：70%（每击至少保留 30% 伤害）。 */
    public static final float MAX_REDUCTION = 0.70F;
    /** 阶段一原本的减伤：75%（对应旧 ×0.25）。 */
    public static final float PHASE_ONE_REDUCTION = 0.75F;
    /** 阶段二原本的减伤：90%（对应旧 ×0.1）。 */
    public static final float PHASE_TWO_REDUCTION = 0.90F;

    private OcureamDefense() {
    }

    /**
     * 计算一次攻击实际进入奥库瑞姆血量结算的伤害。
     *
     * @param rawDamage   原始伤害（攻击方结算后的 hurt 值）
     * @param secondPhase 是否处于阶段二
     * @return 封顶 + 最大减伤后的最终伤害；非法输入返回 0
     */
    public static float mitigate(float rawDamage, boolean secondPhase) {
        if (!Float.isFinite(rawDamage) || rawDamage <= 0.0F) {
            return 0.0F;
        }
        float capped = Math.min(rawDamage, MAX_DAMAGE);
        float requestedReduction = secondPhase ? PHASE_TWO_REDUCTION : PHASE_ONE_REDUCTION;
        float reduction = Math.min(requestedReduction, MAX_REDUCTION);
        return capped * (1.0F - reduction);
    }

    /** 真厨刀伤害放行比例：每击只允许打出目标最大生命的 7%。 */
    public static final float TRUE_CHEF_DAMAGE_RATIO = 0.07F;

    /**
     * 真厨刀“伤害放行”：不吃 70% 最大减伤，也不吃原伤害数值，
     * 每击固定按目标最大生命的 7% 结算，且不超过 {@link #MAX_DAMAGE}（1000 万）。
     */
    public static float mitigateTrueChefsKnife(float rawDamage, float targetMaxHealth) {
        if (!Float.isFinite(rawDamage) || rawDamage <= 0.0F
                || !Float.isFinite(targetMaxHealth) || targetMaxHealth <= 0.0F) {
            return 0.0F;
        }
        return Math.min(targetMaxHealth * TRUE_CHEF_DAMAGE_RATIO, MAX_DAMAGE);
    }
}
