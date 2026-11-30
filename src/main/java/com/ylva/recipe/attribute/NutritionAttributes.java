package com.ylva.recipe.attribute;

import com.ylva.recipe.YlvaRecipe;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class NutritionAttributes {
    /** 属性未被任何修饰符修改时的基础上限。 */
    public static final double DEFAULT_MAX_NUTRITION = 200.0D;
    public static final double MIN_MAX_NUTRITION = 0.0D;
    public static final double MAX_MAX_NUTRITION = 1_000_000.0D;

    /** 1.20.1 原版的安全下落距离阈值，作为新属性的基准值。 */
    public static final double DEFAULT_SAFE_FALL_DISTANCE = 3.0D;

    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, YlvaRecipe.MODID);

    public static final RegistryObject<Attribute> MAX_NUTRITION = ATTRIBUTES.register(
            "max_nutrition",
            () -> new RangedAttribute(
                    "attribute.ylva_recipe.max_nutrition",
                    DEFAULT_MAX_NUTRITION,
                    MIN_MAX_NUTRITION,
                    MAX_MAX_NUTRITION
            ).setSyncable(true)
    );

    /**
     * 「锅气」等营养值提升词条的载体。
     *
     * <p>不会加到玩家身上，只用于给词条一个稳定的属性 ID；
     * 实际效果由 {@code NutritionCalculator} 读取等级后乘算。</p>
     */
    public static final RegistryObject<Attribute> NUTRITION_BOOST = ATTRIBUTES.register(
            "nutrition_boost",
            () -> new RangedAttribute(
                    "attribute.ylva_recipe.nutrition_boost",
                    0.0D,
                    0.0D,
                    1000.0D
            )
    );

    /*
     * 以下四个属性在 1.20.1 原版中不存在（1.20.5 才加入），这里用模组命名空间补上，
     * 效果分别由 TraitEffectsEvents 与 PlayerMixin 还原，避免词条表出现空转的词条。
     */

    /** 挖掘速度倍率，1.0 为原速。 */
    public static final RegistryObject<Attribute> BLOCK_BREAK_SPEED = ATTRIBUTES.register(
            "block_break_speed",
            () -> new RangedAttribute("attribute.ylva_recipe.block_break_speed", 1.0D, 0.0D, 1024.0D)
                    .setSyncable(true)
    );

    /** 水下挖掘速度倍率，只在眼睛浸水时生效。 */
    public static final RegistryObject<Attribute> SUBMERGED_MINING_SPEED = ATTRIBUTES.register(
            "submerged_mining_speed",
            () -> new RangedAttribute("attribute.ylva_recipe.submerged_mining_speed", 1.0D, 0.0D, 1024.0D)
                    .setSyncable(true)
    );

    /** 潜行时的移动速度倍率，只在潜行时生效。 */
    public static final RegistryObject<Attribute> SNEAKING_SPEED = ATTRIBUTES.register(
            "sneaking_speed",
            () -> new RangedAttribute("attribute.ylva_recipe.sneaking_speed", 1.0D, 0.0D, 1024.0D)
                    .setSyncable(true)
    );

    /** 安全下落距离（格），低于该高度的下落不受伤。 */
    public static final RegistryObject<Attribute> SAFE_FALL_DISTANCE = ATTRIBUTES.register(
            "safe_fall_distance",
            () -> new RangedAttribute("attribute.ylva_recipe.safe_fall_distance",
                    DEFAULT_SAFE_FALL_DISTANCE, 0.0D, 1024.0D)
                    .setSyncable(true)
    );

    private NutritionAttributes() {
    }
}
