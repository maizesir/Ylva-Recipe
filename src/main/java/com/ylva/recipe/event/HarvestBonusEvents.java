package com.ylva.recipe.event;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.trait.CraftedTraits;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * 【泥土芬芳】的触发：收获成熟作物时，有概率让掉落的蔬菜带上额外生命值词条。
 */
@EventBusSubscriber(modid = YlvaRecipe.MODID)
public final class HarvestBonusEvents {
    private static final double CHANCE = 0.1D;
    private static final String LABEL = "泥土芬芳";
    private static final TagKey<Item> CROPS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "crops"));

    private HarvestBonusEvents() {
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        if (event.getBreaker() == null) {
            return;
        }
        BlockState state = event.getState();
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
            return;
        }
        if (event.getLevel().random.nextDouble() >= CHANCE) {
            return;
        }
        for (ItemEntity entity : event.getDrops()) {
            ItemStack drop = entity.getItem();
            if (drop.isEmpty() || !drop.is(CROPS)) {
                continue;
            }
            CraftedTraits.appendBonus(drop, Attributes.MAX_HEALTH, 1, LABEL, 0L);
        }
    }
}
