package com.ylva.recipe.trait;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.attribute.NutritionAttributes;
import com.ylva.recipe.nutrition.NutritionData;
import com.ylva.recipe.nutrition.NutritionEntry;
import com.ylva.recipe.nutrition.NutritionManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.fml.ModList;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 把料理词条换算成玩家属性奖励。
 *
 * <p>先按属性汇总词条强度 P，再通过饱和曲线得到加成比例；模组数量决定使用
 * 「基础属性」还是「现有属性」作为参考，两者之间用 logistic 权重平滑过渡。</p>
 *
 * <p>只在营养值发生变化（进食、每 6 秒流失、上限调整、登录重生）时重算。</p>
 */
public final class TraitAttributeHandler {
    private static final double EPSILON = 1.0E-9D;
    /** 属性基准下限：默认值为 0 的属性按 1 计算，避免词条完全失效。 */
    private static final double MIN_ATTRIBUTE_BASE = 1.0D;
    private static final String MODIFIER_PREFIX = YlvaRecipe.MODID + ":trait_";

    private TraitAttributeHandler() {
    }

    public static void recalculate(ServerPlayer player) {
        clear(player);

        NutritionData data = NutritionManager.data(player);
        double total = data.total();
        double cap = NutritionManager.getMax(player);
        if (total <= 0.0D || cap <= 0.0D) {
            return;
        }

        // S 超过上限时按比例归一化，避免旧存档的超额营养值放大 P。
        double normalization = total > cap ? cap / total : 1.0D;
        double beta = TraitConfig.multiComponentBeta();

        Map<Attribute, Double> normalStrengths = new LinkedHashMap<>();
        Map<Attribute, Double> bonusStrengths = new LinkedHashMap<>();
        long now = System.currentTimeMillis();

        for (NutritionEntry entry : data.entries()) {
            // 优先使用进食时记录的实际食材词条，旧数据回退到物品默认词条
            List<DishTrait> traits = entry.traits().isEmpty()
                    ? TraitConfig.traitsFor(entry.source())
                    : TraitConfig.fromSnapshot(entry.traits());
            if (traits.isEmpty()) {
                continue;
            }

            Map<Attribute, Integer> netLevels = new LinkedHashMap<>();
            Map<Attribute, Integer> bonusLevels = new LinkedHashMap<>();
            int components = 0;
            for (DishTrait trait : traits) {
                if (trait.expired(now) || trait.special()) {
                    continue;
                }
                // 「锅气」只影响营养值，不参与属性加成
                if (trait.attribute() == NutritionAttributes.NUTRITION_BOOST.get()) {
                    continue;
                }
                if (trait.bonus()) {
                    bonusLevels.merge(trait.attribute(), trait.level(), Integer::sum);
                } else {
                    netLevels.merge(trait.attribute(), trait.level(), Integer::sum);
                }
                components++;
            }
            if (components == 0) {
                continue;
            }

            double effective = entry.amount() * normalization / (1.0D + beta * (components - 1));
            for (Map.Entry<Attribute, Integer> level : netLevels.entrySet()) {
                normalStrengths.merge(level.getKey(), level.getValue() * effective / cap, Double::sum);
            }
            for (Map.Entry<Attribute, Integer> level : bonusLevels.entrySet()) {
                bonusStrengths.merge(level.getKey(), level.getValue() * effective / cap, Double::sum);
            }
        }

        if (normalStrengths.isEmpty() && bonusStrengths.isEmpty()) {
            return;
        }

        TraitConfig.Curve lowMod = TraitConfig.lowMod();
        TraitConfig.Curve highMod = TraitConfig.highMod();
        double weight = highModWeight(ModList.get().size());

        Set<Attribute> attributes = new LinkedHashSet<>(normalStrengths.keySet());
        attributes.addAll(bonusStrengths.keySet());

        int index = 0;
        for (Attribute attribute : attributes) {
            double normalStrength = normalStrengths.getOrDefault(attribute, 0.0D);
            double bonusStrength = bonusStrengths.getOrDefault(attribute, 0.0D);

            // 额外词条独立走一次曲线再相加，负数词条不会把它抵消掉
            double lowRate = lowMod.rate(normalStrength) + lowMod.rate(bonusStrength);
            double highRate = highMod.rate(normalStrength) + highMod.rate(bonusStrength);

            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }

            // 用玩家自己的属性基础值，而不是 Attribute 的通用默认值：
            // 例如移动速度的通用默认值是 0.7，而玩家实际只有 0.1。
            double baseValue = instance.getBaseValue();
            double existing = instance.getValue();
            // 基础为 0 的属性给 1 倍放大基数，避免词条完全失效；
            // 非零基础保持原值，避免把 0.1 这类小数值放大成 1。
            double amplification = Math.abs(baseValue) < EPSILON ? MIN_ATTRIBUTE_BASE : baseValue;

            double reference = (1.0D - weight) * baseValue + weight * existing;
            double delta = (1.0D - weight) * amplification * lowRate + weight * existing * highRate;
            double modifierValue = reference + delta - existing;

            if (Math.abs(modifierValue) < EPSILON) {
                continue;
            }

            instance.addTransientModifier(new AttributeModifier(
                    modifierId(index),
                    MODIFIER_PREFIX + index,
                    modifierValue,
                    AttributeModifier.Operation.ADDITION
            ));
            index++;
        }
    }

    /** 模组数量越多，越偏向高模组曲线；50 个模组时为 0.5。 */
    private static double highModWeight(int modCount) {
        double center = TraitConfig.modSmoothCenter();
        double width = Math.max(TraitConfig.modSmoothWidth(), 0.1D);
        return 1.0D / (1.0D + Math.exp(-((double) modCount - center) / width));
    }

    /** 1.20.1 的属性修饰符用 UUID 标识，按序号生成固定 UUID 以便覆盖式重算。 */
    private static UUID modifierId(int index) {
        return UUID.nameUUIDFromBytes((MODIFIER_PREFIX + index).getBytes(StandardCharsets.UTF_8));
    }

    /** 移除本模组此前添加的所有词条修饰符，避免重复叠加。 */
    private static void clear(ServerPlayer player) {
        for (Attribute attribute : TraitConfig.trackedAttributes()) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            // getModifiers 返回的已经是不可变快照，无需再复制一份就能安全地边遍历边移除
            for (AttributeModifier modifier : instance.getModifiers()) {
                if (modifier.getName().startsWith(MODIFIER_PREFIX)) {
                    instance.removeModifier(modifier.getId());
                }
            }
        }
    }
}
