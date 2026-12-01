package com.ylva.recipe.trait;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;

/**
 * 一条料理词条。
 *
 * @param attribute 词条绑定的属性
 * @param level     词条等级，可以为负数
 * @param special   特殊词条标记，显示为蓝色且不参与属性结算
 * @param bonus     额外词条：独立结算，不会被负数词条抵消
 * @param label     自定义名称（如「泥土芬芳」「锅气」），为空时使用形态描述
 * @param expiresAt 过期时间（现实时间毫秒），0 表示永久
 */
public record DishTrait(Holder<Attribute> attribute, int level, boolean special, boolean bonus,
                        String label, long expiresAt) {
    public DishTrait(Holder<Attribute> attribute, int level, boolean special) {
        this(attribute, level, special, false, "", 0L);
    }

    public DishTrait(Holder<Attribute> attribute, int level, boolean special, boolean bonus, String label) {
        this(attribute, level, special, bonus, label, 0L);
    }

    /** 是否已经过期（基于现实时间）。 */
    public boolean expired() {
        return expired(System.currentTimeMillis());
    }

    /**
     * 使用调用方给定的「当前时间」判断过期。
     *
     * <p>批量处理词条时只需取一次时间，避免每条都做一次系统调用。</p>
     */
    public boolean expired(long now) {
        return this.expiresAt > 0L && now > this.expiresAt;
    }
}
