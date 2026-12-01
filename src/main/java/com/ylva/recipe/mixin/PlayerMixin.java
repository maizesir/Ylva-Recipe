package com.ylva.recipe.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/**
 * mixin 入口占位。
 *
 * <p>农夫乐事的厨锅取餐逻辑没有公开事件，后续需要在
 * {@code CookingPotResultSlot} 上注入，记录实际使用的食材并写入成品。
 * 这里先建立可用的 mixin 环境，不包含任何注入。</p>
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
}
