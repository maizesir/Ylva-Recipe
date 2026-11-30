package com.ylva.recipe.mixin;

import com.ylva.recipe.trait.CraftedTraits;
import com.ylva.recipe.trait.DishTrait;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * 工作台合成时，把合成网格里实际使用的食材词条写入成品。
 *
 * <p>注入在 {@code onTake} 头部，此时合成网格尚未被消耗。</p>
 */
@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
    @Shadow
    @Final
    private CraftingContainer craftSlots;

    @Inject(method = "onTake", at = @At("HEAD"))
    private void ylva$captureCraftedTraits(Player player, ItemStack stack, CallbackInfo ci) {
        if (player.level().isClientSide || !stack.has(DataComponents.FOOD)) {
            return;
        }

        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
            inputs.add(this.craftSlots.getItem(i));
        }

        List<DishTrait> traits = CraftedTraits.sum(inputs);
        CraftedTraits.write(stack, traits);
    }
}
