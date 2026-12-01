package com.ylva.recipe.item;

import com.ylva.recipe.YlvaRecipe;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(YlvaRecipe.MODID);

    public static final DeferredItem<Item> ENDER_THERMOS = ITEMS.register(
            "ender_thermos",
            () -> new EnderThermosItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<Item> CLOTH_LUNCHBOX = ITEMS.register(
            "cloth_lunchbox",
            () -> new ClothLunchboxItem(new Item.Properties().stacksTo(1))
    );

    private ModItems() {
    }
}
