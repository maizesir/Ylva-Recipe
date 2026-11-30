package com.ylva.recipe.mixin;

import com.ylva.recipe.event.HarvestBonus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * 1.20.1 没有方块掉落事件，这里在 {@code Block#getDrops} 返回前补上【泥土芬芳】。
 *
 * <p>选择这个方法而不是 {@code dropResources}：它同时拿到方块状态与实际破坏者，
 * 且不需要重写原版的掉落流程。</p>
 */
@Mixin(Block.class)
public abstract class BlockDropsMixin {
    @Inject(
            method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;",
            at = @At("RETURN")
    )
    private static void ylva$harvestBonus(BlockState state, ServerLevel level, BlockPos pos,
                                          BlockEntity blockEntity, Entity entity, ItemStack tool,
                                          CallbackInfoReturnable<List<ItemStack>> cir) {
        HarvestBonus.decorate(level, state, entity, cir.getReturnValue());
    }
}
