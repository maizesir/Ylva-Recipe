package com.ylva.recipe.client;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.item.EnderThermosItem;
import com.ylva.recipe.item.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * 客户端模型属性：保温桶根据内部是否有食物切换贴图。
 */
@EventBusSubscriber(modid = YlvaRecipe.MODID, value = Dist.CLIENT)
public final class ClientSetup {
    public static final ResourceLocation FILLED_PROPERTY =
            ResourceLocation.fromNamespaceAndPath(YlvaRecipe.MODID, "filled");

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
