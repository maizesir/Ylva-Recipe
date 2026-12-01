package com.ylva.recipe.event;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.item.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/**
 * 把两个收纳物品放进创造模式「工具」栏。
 */
@EventBusSubscriber(modid = YlvaRecipe.MODID)
public final class CreativeTabEvents {
    private CreativeTabEvents() {
    }

    @SubscribeEvent
    public static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.ENDER_THERMOS.get());
            event.accept(ModItems.CLOTH_LUNCHBOX.get());
        }
    }
}
