package com.ylva.recipe.nutrition;

import com.ylva.recipe.attribute.NutritionAttributes;
import com.ylva.recipe.trait.DishTrait;
import com.ylva.recipe.trait.TraitConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 食物营养值计算。
 *
 * <p>基础值 = 饥饿值 * 1.5 + 饱和度 * 2。</p>
 *
 * <p>1.20.5 起 {@link FoodProperties#saturation()} 返回的已经是实际饱和度
 * （饥饿值 * 饱和倍率 * 2），这里直接使用，不再二次换算。</p>
 *
 * <p>规则 1：饱和度 > 饥饿值 * 1.8 时，忽略饥饿值部分，基础值再减半。</p>
 *
 * <p>食物自带的效果（buff / debuff）不再影响营养值，最终结果不低于 0。
 * 农夫乐事的盘装菜品（如盘装烤鸡）本身就是分装后的单份，直接使用其食物数值，不再二次分摊。</p>
 */
public final class NutritionCalculator {
    private static final double HUNGER_WEIGHT = 1.5D;
    private static final double SATURATION_WEIGHT = 2.0D;
    private static final double HIGH_SATURATION_RATIO = 1.8D;
    private static final double HIGH_SATURATION_MULTIPLIER = 0.5D;

    private NutritionCalculator() {
    }

    public static double calculate(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food == null) {
            return 0.0D;
        }
        return calculate(food, TraitConfig.traitsFor(stack));
    }

    /**
     * 已经拿到词条列表时直接复用。
     *
     * <p>tooltip 与保温桶选食都会先取一次词条，再算营养值；
     * 走这个重载可以避免重复解析成品的词条快照。</p>
     */
    public static double calculate(FoodProperties food, List<DishTrait> traits) {
        double value = calculate(food);
        int boost = nutritionBoost(traits);
        return boost > 0 ? value * (1.0D + 0.1D * boost) : value;
    }

    /** 「锅气」等营养值提升词条的等级总和；过期词条不生效。 */
    private static int nutritionBoost(List<DishTrait> traits) {
        int boost = 0;
        long now = System.currentTimeMillis();
        for (DishTrait trait : traits) {
            if (trait.expired(now)) {
                continue;
            }
            if (trait.attribute().value() == NutritionAttributes.NUTRITION_BOOST.get()) {
                boost += trait.level();
            }
        }
        return boost;
    }

    public static double calculate(FoodProperties food) {
        double hunger = food.nutrition();
        double saturation = food.saturation();

        double base;
        if (saturation > hunger * HIGH_SATURATION_RATIO) {
            // 规则 1：饱和度过高时忽略饥饿值部分，基础营养值减半。
            base = saturation * SATURATION_WEIGHT * HIGH_SATURATION_MULTIPLIER;
        } else {
            base = hunger * HUNGER_WEIGHT + saturation * SATURATION_WEIGHT;
        }
        return Math.max(0.0D, base);
    }
}
