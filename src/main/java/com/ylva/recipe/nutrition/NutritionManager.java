package com.ylva.recipe.nutrition;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.attribute.NutritionAttributes;
import com.ylva.recipe.capability.ModCapabilities;
import com.ylva.recipe.capability.NutritionProvider;
import com.ylva.recipe.trait.DishTrait;
import com.ylva.recipe.trait.TraitConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class NutritionManager {
    /** 把配置文件中的基础上限映射到属性上的修饰符 id。 */
    private static final UUID CONFIG_MAX_MODIFIER_ID =
            UUID.fromString("3f6c1a2e-9b04-4d1a-8f7e-5c2b1d0a6e47");
    private static final String CONFIG_MAX_MODIFIER_NAME = YlvaRecipe.MODID + ":config_max_nutrition";

    private NutritionManager() {
    }

    public static NutritionData data(Player player) {
        return player.getCapability(ModCapabilities.NUTRITION)
                .map(NutritionProvider::data)
                .orElseGet(NutritionData::new);
    }

    public static double get(Player player) {
        return data(player).total();
    }

    /** 营养值明细，先吃下的食物在前。后续机制可据此按来源区分。 */
    public static List<NutritionEntry> entries(Player player) {
        return data(player).entries();
    }

    /** 指定食物来源当前还剩下多少营养值。 */
    public static double getFrom(Player player, ResourceLocation source) {
        return data(player).amountFrom(source);
    }

    public static double getMax(Player player) {
        AttributeInstance attribute = player.getAttribute(NutritionAttributes.MAX_NUTRITION.get());
        return attribute == null ? NutritionAttributes.DEFAULT_MAX_NUTRITION : attribute.getValue();
    }

    /**
     * 追加一份食物提供的营养值，同时记录该食物的词条快照。
     * 超过上限的部分会被丢弃，不会进入明细队列。
     */
    public static void add(Player player, ItemStack stack, double amount) {
        double available = getMax(player) - get(player);
        if (available <= 0.0D || amount <= 0.0D) {
            return;
        }
        ResourceLocation source = BuiltInRegistries.ITEM.getKey(stack.getItem());
        data(player).add(source, Math.min(amount, available), snapshotOf(TraitConfig.traitsFor(stack)));
    }

    /** 把词条列表转成可序列化的快照（属性注册名 → 等级）。 */
    private static Map<String, Integer> snapshotOf(List<DishTrait> traits) {
        if (traits.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> snapshot = new LinkedHashMap<>();
        for (DishTrait trait : traits) {
            ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(trait.attribute());
            if (id != null) {
                snapshot.put(id.toString(), trait.level());
            }
        }
        return Map.copyOf(snapshot);
    }

    /**
     * 从先吃下的食物开始扣减营养值，返回实际扣除的数量。
     */
    public static double decay(Player player, double amount) {
        return data(player).consume(amount);
    }

    /**
     * 将配置中的基础上限作为属性修饰符应用到玩家。
     * 属性本身默认 200，因此这里只补上配置值与默认值的差额；
     * 数据包/命令/其他 mod 添加的修饰符仍然照常叠加。
     */
    public static void applyConfigMaxModifier(Player player, double configuredMax) {
        AttributeInstance attribute = player.getAttribute(NutritionAttributes.MAX_NUTRITION.get());
        if (attribute == null) {
            return;
        }

        attribute.removeModifier(CONFIG_MAX_MODIFIER_ID);
        double delta = configuredMax - NutritionAttributes.DEFAULT_MAX_NUTRITION;
        if (Math.abs(delta) > 1.0E-6D) {
            attribute.addTransientModifier(new AttributeModifier(
                    CONFIG_MAX_MODIFIER_ID,
                    CONFIG_MAX_MODIFIER_NAME,
                    delta,
                    AttributeModifier.Operation.ADDITION
            ));
        }

        // 上限被调低时，从最后吃下的那份开始削减。
        data(player).trimTo(getMax(player));
    }
}
