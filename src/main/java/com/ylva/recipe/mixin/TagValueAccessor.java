package com.ylva.recipe.mixin;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 读取 {@link Ingredient.TagValue} 的 tag 字段。
 *
 * <p>1.20.1 的 TagValue 没有公开访问器，而标签兜底需要拿到 TagKey。</p>
 */
@Mixin(Ingredient.TagValue.class)
public interface TagValueAccessor {
    @Accessor("tag")
    TagKey<Item> ylva$tag();
}
