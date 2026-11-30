package com.ylva.recipe.mixin;

import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 读取 {@link ResultSlot} 的合成网格。
 *
 * <p>用访问器而不是 {@code @Shadow} 字段：Mixin 注解处理器只把访问器写进 refmap，
 * 影子字段在正式环境（SRG 名）里会解析不到。</p>
 */
@Mixin(ResultSlot.class)
public interface ResultSlotAccessor {
    @Accessor("craftSlots")
    CraftingContainer ylva$craftSlots();
}
