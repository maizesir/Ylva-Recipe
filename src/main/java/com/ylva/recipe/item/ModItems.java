package com.ylva.recipe.item;

import com.ylva.recipe.YlvaRecipe;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, YlvaRecipe.MODID);

    public static final RegistryObject<Item> ENDER_THERMOS = ITEMS.register(
            "ender_thermos",
            () -> new EnderThermosItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> CLOTH_LUNCHBOX = ITEMS.register(
            "cloth_lunchbox",
            () -> new ClothLunchboxItem(new Item.Properties().stacksTo(1))
    );

    private ModItems() {
    }
}
