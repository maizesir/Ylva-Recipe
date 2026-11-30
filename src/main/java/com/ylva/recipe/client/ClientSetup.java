package com.ylva.recipe.client;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.item.EnderThermosItem;
import com.ylva.recipe.item.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * 客户端模型属性：保温桶根据内部是否有食物切换贴图。
 */
@Mod.EventBusSubscriber(modid = YlvaRecipe.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
    public static final ResourceLocation FILLED_PROPERTY =
            new ResourceLocation(YlvaRecipe.MODID, "filled");

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                ModItems.ENDER_THERMOS.get(),
                FILLED_PROPERTY,
                (stack, level, entity, seed) -> EnderThermosItem.isFilled(stack) ? 1.0F : 0.0F
        ));
    }
}
