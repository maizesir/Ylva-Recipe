package com.ylva.recipe;

import com.ylva.recipe.attribute.NutritionAttributes;
import com.ylva.recipe.attachment.NutritionAttachments;
import com.ylva.recipe.config.YlvaConfig;
import com.ylva.recipe.item.ModItems;
import com.ylva.recipe.trait.TraitConfigEvents;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;

@Mod(YlvaRecipe.MODID)
public class YlvaRecipe {
    public static final String MODID = "ylva_recipe";

    public YlvaRecipe(IEventBus modBus, ModContainer container) {
        NutritionAttachments.ATTACHMENT_TYPES.register(modBus);
        NutritionAttributes.ATTRIBUTES.register(modBus);
        ModItems.ITEMS.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, YlvaConfig.SPEC);
        modBus.addListener(this::onEntityAttributeModification);
        modBus.addListener(TraitConfigEvents::onLoading);
        modBus.addListener(TraitConfigEvents::onReloading);
    }

    private void onEntityAttributeModification(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, NutritionAttributes.MAX_NUTRITION);
    }
}
