package com.ylva.recipe.item;

import com.ylva.recipe.menu.FoodBoxContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 粗布饭盒：9 格食物，右键打开界面。
 */
public class ClothLunchboxItem extends Item {
    public static final int SLOT_COUNT = 9;
    public static final int ROWS = 1;
    public static final String INVENTORY_KEY = "cloth_lunchbox_inventory";

    public ClothLunchboxItem(Properties properties) {
        super(properties);
    }

    /** 内部是否存有食物。 */
    @SuppressWarnings("deprecation") // getUnsafe 只读访问，避免每次深拷贝整棵 NBT
    public static boolean hasStoredItems(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return false;
        }
        CompoundTag tag = data.getUnsafe();
        return tag.contains(INVENTORY_KEY, Tag.TAG_LIST)
                && !tag.getList(INVENTORY_KEY, Tag.TAG_COMPOUND).isEmpty();
    }

    /**
     * 写入 CUSTOM_DATA 后原版不再自动追加模组名，这里在有内容时手动补上。
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (hasStoredItems(stack)) {
            tooltip.add(Component.literal("Ylva Recipe").withStyle(ChatFormatting.BLUE));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            FoodBoxContainer container = FoodBoxContainer.from(
                    stack, SLOT_COUNT, INVENTORY_KEY, level.registryAccess());
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new ChestMenu(MenuType.GENERIC_9x1, id, inv, container, ROWS) {
                        @Override
                        public void removed(Player closingPlayer) {
                            super.removed(closingPlayer);
                            container.saveTo(stack, INVENTORY_KEY, closingPlayer.registryAccess());
                        }
                    },
                    Component.translatable("container.ylva_recipe.cloth_lunchbox")));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
