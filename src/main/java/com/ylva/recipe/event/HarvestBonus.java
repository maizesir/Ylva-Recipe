package com.ylva.recipe.event;

import com.ylva.recipe.trait.CraftedTraits;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * 【泥土芬芳】的触发：收获成熟作物时，有概率让掉落的蔬菜带上额外生命值词条。
 *
 * <p>1.20.1 没有 {@code BlockDropsEvent}，改由 {@code BlockDropsMixin} 在
 * {@code Block#getDrops} 返回处调用，判定条件与 1.21 版本保持一致。</p>
 */
public final class HarvestBonus {
    private static final double CHANCE = 0.1D;
    private static final String LABEL = "泥土芬芳";
    private static final TagKey<Item> CROPS = TagKey.create(Registries.ITEM,
            new ResourceLocation("c", "crops"));

    private HarvestBonus() {
    }

    /** 就地给成熟作物的掉落物追加词条；不满足条件时原样返回。 */
    public static void decorate(ServerLevel level, BlockState state, Entity breaker, List<ItemStack> drops) {
        if (breaker == null || drops.isEmpty()) {
            return;
        }
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
            return;
        }
        if (level.random.nextDouble() >= CHANCE) {
            return;
        }
        for (ItemStack drop : drops) {
            if (!drop.isEmpty() && drop.is(CROPS)) {
                CraftedTraits.appendBonus(drop, Attributes.MAX_HEALTH, 1, LABEL, 0L);
            }
        }
    }
}
