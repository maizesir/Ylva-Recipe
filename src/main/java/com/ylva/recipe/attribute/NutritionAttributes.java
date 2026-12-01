package com.ylva.recipe.attribute;

import com.ylva.recipe.YlvaRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NutritionAttributes {
    /** 属性未被任何修饰符修改时的基础上限。 */
    public static final double DEFAULT_MAX_NUTRITION = 200.0D;
    public static final double MIN_MAX_NUTRITION = 0.0D;
    public static final double MAX_MAX_NUTRITION = 1_000_000.0D;

    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, YlvaRecipe.MODID);

    public static final DeferredHolder<Attribute, Attribute> MAX_NUTRITION = ATTRIBUTES.register(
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
    public static final DeferredHolder<Attribute, Attribute> NUTRITION_BOOST = ATTRIBUTES.register(
            "nutrition_boost",
            () -> new RangedAttribute(
                    "attribute.ylva_recipe.nutrition_boost",
                    0.0D,
                    0.0D,
                    1000.0D
            )
    );

    private NutritionAttributes() {
    }
}
