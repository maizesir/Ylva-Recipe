package com.ylva.recipe.menu;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * 只允许存放食物的容器。
 */
public class FoodBoxContainer extends SimpleContainer {
    public FoodBoxContainer(int size) {
        super(size);
    }

    public static boolean isFood(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem().getFoodProperties() != null;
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
    public static FoodBoxContainer from(ItemStack host, int size, String key) {
        FoodBoxContainer container = new FoodBoxContainer(size);
        CompoundTag tag = host.getTag();
        if (tag != null && tag.contains(key, Tag.TAG_LIST)) {
            container.fromTag(tag.getList(key, Tag.TAG_COMPOUND));
        }
        return container;
    }

    /** 把内容写回物品的 NBT。 */
    public void saveTo(ItemStack host, String key) {
        host.getOrCreateTag().put(key, createTag());
    }
}
