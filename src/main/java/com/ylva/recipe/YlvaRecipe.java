package com.ylva.recipe;

import com.ylva.recipe.attribute.NutritionAttributes;
import com.ylva.recipe.capability.NutritionProvider;
import com.ylva.recipe.config.YlvaConfig;
import com.ylva.recipe.item.ModItems;
import com.ylva.recipe.trait.TraitConfigEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.eventbus.api.IEventBus;

@Mod(YlvaRecipe.MODID)
public class YlvaRecipe {
    public static final String MODID = "ylva_recipe";

    public YlvaRecipe() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        NutritionAttributes.ATTRIBUTES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, YlvaConfig.SPEC);

        modBus.addListener(this::onRegisterCapabilities);
        modBus.addListener(this::onEntityAttributeModification);
        modBus.addListener(TraitConfigEvents::onLoading);
        modBus.addListener(TraitConfigEvents::onReloading);
    }

    private void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(NutritionProvider.class);
    }

    private void onEntityAttributeModification(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, NutritionAttributes.MAX_NUTRITION.get());
        // 1.20.1 原版没有这四个属性，注册后仍需显式加到玩家身上，否则 getAttribute 返回 null
        event.add(EntityType.PLAYER, NutritionAttributes.BLOCK_BREAK_SPEED.get());
        event.add(EntityType.PLAYER, NutritionAttributes.SUBMERGED_MINING_SPEED.get());
        event.add(EntityType.PLAYER, NutritionAttributes.SNEAKING_SPEED.get());
        event.add(EntityType.PLAYER, NutritionAttributes.SAFE_FALL_DISTANCE.get());
    }
}
