package com.ylva.recipe.nutrition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * 一份食物贡献的营养值记录。
 *
 * @param source 食物注册名，用于区分营养值来源
 * @param amount 该份食物当前剩余的营养值
 * @param traits 吃下时该食物的词条快照（属性注册名 → 等级），用于按实际食材结算属性
 */
public record NutritionEntry(ResourceLocation source, double amount, Map<String, Integer> traits) {
    public static final Codec<NutritionEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("source").forGetter(NutritionEntry::source),
            Codec.DOUBLE.fieldOf("amount").forGetter(NutritionEntry::amount),
            Codec.unboundedMap(Codec.STRING, Codec.INT)
                    .optionalFieldOf("traits", Map.of())
                    .forGetter(NutritionEntry::traits)
    ).apply(instance, NutritionEntry::new));
}
