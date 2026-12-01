package com.ylva.recipe.menu;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.NotNull;

/**
 * 只允许存放食物的容器。
 */
public class FoodBoxContainer extends SimpleContainer {
    public FoodBoxContainer(int size) {
        super(size);
    }

    public static boolean isFood(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD);
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return isFood(stack);
    }

    /**
     * 准入检查只放在 {@link #canPlaceItem}。
     *
     * <p>不能在 {@code setItem} 里静默忽略非食物：Shift 快速移动会先从源堆分割出物品、
     * 再调用 {@code setItem}，忽略后就等于把物品吞掉了。</p>
     */
    @Override
    public void setItem(int index, @NotNull ItemStack stack) {
        super.setItem(index, stack);
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int index) {
        ItemStack removed = super.removeItemNoUpdate(index);
        if (!removed.isEmpty()) {
            this.setChanged();
        }
        return removed;
    }

    /** 从物品的 NBT 读取内容。 */
    @SuppressWarnings("deprecation") // getUnsafe 只读访问，避免每次解析前深拷贝整棵 NBT
    public static FoodBoxContainer from(ItemStack host, int size, String key, HolderLookup.Provider registries) {
        FoodBoxContainer container = new FoodBoxContainer(size);
        CustomData data = host.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return container;
        }
        CompoundTag tag = data.getUnsafe();
        if (tag.contains(key, Tag.TAG_LIST)) {
            container.fromTag(tag.getList(key, Tag.TAG_COMPOUND), registries);
        }
        return container;
    }

    /** 把内容写回物品的 NBT。 */
    public void saveTo(ItemStack host, String key, HolderLookup.Provider registries) {
        // CustomData.update 内部只拷贝一次，比 copyTag + of(tag) 少一次深拷贝
        CustomData.update(DataComponents.CUSTOM_DATA, host, tag -> tag.put(key, createTag(registries)));
    }
}
