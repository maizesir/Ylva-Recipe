package com.ylva.recipe.compat;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.trait.TraitConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RecipesUpdatedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 客户端侧的厨锅配方兼容：tooltip 需要与服务端一致的词条数据。
 */
@Mod.EventBusSubscriber(modid = YlvaRecipe.MODID, value = Dist.CLIENT)
public final class CookingPotClientCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("ylva_recipe");

    private CookingPotClientCompat() {
    }

    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        try {
            TraitConfig.rebuildDynamicTraits(event.getRecipeManager());
        } catch (Throwable throwable) {
            LOGGER.error("Failed to rebuild food trait data on client", throwable);
        }
    }
}
