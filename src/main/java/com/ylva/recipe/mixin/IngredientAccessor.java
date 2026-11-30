package com.ylva.recipe.mixin;

import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 读取 {@link Ingredient} 的 values 字段。
 *
 * <p>1.20.1 没有公开访问器，而推导词条时需要按标签兜底
 * （标签未加载时按标签路径猜物品），所以补一个访问器。</p>
 */
@Mixin(Ingredient.class)
public interface IngredientAccessor {
    @Accessor("values")
    Ingredient.Value[] ylva$values();
}
