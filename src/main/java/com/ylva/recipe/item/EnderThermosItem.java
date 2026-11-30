package com.ylva.recipe.item;

import com.ylva.recipe.menu.FoodBoxContainer;
import com.ylva.recipe.nutrition.NutritionCalculator;
import com.ylva.recipe.nutrition.NutritionManager;
import com.ylva.recipe.trait.TraitAttributeHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.List;

/**
 * 末影保温桶：27 格食物，潜行右键打开界面，直接右键食用营养值最高的一份。
 *
 * <p>直接食用需要按住右键，持续时间是所吃那份食物的一半。</p>
 *
 * <p>界面直接复用原版三行箱子菜单类型，存入限制由 {@link FoodBoxContainer} 的
 * {@code canPlaceItem} 保证，避免自定义 MenuType 在客户端重建时出问题。</p>
 */
public class EnderThermosItem extends Item {
    public static final int SLOT_COUNT = 27;
    public static final int ROWS = 3;
    public static final String INVENTORY_KEY = "ender_thermos_inventory";

    /**
     * 最近一次解析结果的缓存。
     *
     * <p>{@code getUseDuration} 在按住右键期间每 tick 会被调用两次，
     * 每次都重新解析 27 格 NBT 会持续产生大量临时对象。</p>
     *
     * <p>缓存里只放计算结果，物品与 NBT 用弱引用做版本校验：静态字段不应该
     * 长期持有 {@link ItemStack}，否则玩家下线后那份物品（含 27 格内容）仍会被线程挂住。</p>
     */
    private static final ThreadLocal<ThermosCache> CACHE = ThreadLocal.withInitial(ThermosCache::new);

    public EnderThermosItem(Properties properties) {
        super(properties);
    }

    private static final class ThermosCache {
        private WeakReference<ItemStack> host = new WeakReference<>(ItemStack.EMPTY);
        private WeakReference<CompoundTag> data = new WeakReference<>(null);
        private boolean valid;
        private boolean hasFood;
        private int duration;
    }

    /** 内部是否存有食物，用于切换贴图。 */
    public static boolean isFilled(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null
                && tag.contains(INVENTORY_KEY, Tag.TAG_LIST)
                && !tag.getList(INVENTORY_KEY, Tag.TAG_COMPOUND).isEmpty();
    }

    /**
     * 写入 NBT 后原版不再自动追加模组名，这里在有内容时手动补上，
     * 保证物品提示末行始终显示所属模组。
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (isFilled(stack)) {
            tooltip.add(Component.literal("Ylva Recipe").withStyle(ChatFormatting.BLUE));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isCrouching()) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                FoodBoxContainer container = FoodBoxContainer.from(stack, SLOT_COUNT, INVENTORY_KEY);
                serverPlayer.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new ChestMenu(MenuType.GENERIC_9x3, id, inv, container, ROWS) {
                            @Override
                            public void removed(Player closingPlayer) {
                                super.removed(closingPlayer);
                                container.saveTo(stack, INVENTORY_KEY);
                                invalidateCache();
                            }
                        },
                        Component.translatable("container.ylva_recipe.ender_thermos")));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        if (!lookup(stack).hasFood) {
            return InteractionResultHolder.fail(stack);
        }

        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    /** 食用时长取所吃那份食物的一半，至少 1 tick。 */
    @Override
    public int getUseDuration(ItemStack stack) {
        return lookup(stack).duration;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return stack;
        }

        FoodBoxContainer container = FoodBoxContainer.from(stack, SLOT_COUNT, INVENTORY_KEY);
        int bestSlot = findBestFood(container);
        if (bestSlot < 0) {
            return stack;
        }

        ItemStack food = container.getItem(bestSlot);
        ItemStack single = food.copyWithCount(1);
        ItemStack result = player.eat(level, single);

        if (player instanceof ServerPlayer serverPlayer) {
            NutritionManager.add(serverPlayer, single, NutritionCalculator.calculate(single));
            TraitAttributeHandler.recalculate(serverPlayer);
        }

        food.shrink(1);
        container.setItem(bestSlot, food.isEmpty() ? ItemStack.EMPTY : food);
        container.saveTo(stack, INVENTORY_KEY);
        invalidateCache();

        if (!result.isEmpty() && !result.is(food.getItem())) {
            if (!player.getInventory().add(result)) {
                player.drop(result, false);
            }
        }
        return stack;
    }

    /** 内容被改写后丢弃缓存。 */
    private static void invalidateCache() {
        ThermosCache cache = CACHE.get();
        cache.valid = false;
        cache.host.clear();
        cache.data.clear();
        cache.hasFood = false;
        cache.duration = 0;
    }

    /** 取缓存中的解析结果；缓存失效时才解析容器内容。 */
    private static ThermosCache lookup(ItemStack host) {
        CompoundTag data = host.getTag();
        ThermosCache cache = CACHE.get();
        if (cache.valid && cache.host.get() == host && cache.data.get() == data) {
            return cache;
        }

        FoodBoxContainer container = FoodBoxContainer.from(host, SLOT_COUNT, INVENTORY_KEY);
        int bestSlot = findBestFood(container);
        boolean hasFood = bestSlot >= 0;
        // 1.20.1 的 getUseDuration 不依赖实体，可以直接把结果缓存下来
        int duration = hasFood ? Math.max(1, container.getItem(bestSlot).getUseDuration() / 2) : 0;

        cache.host = new WeakReference<>(host);
        cache.data = new WeakReference<>(data);
        cache.hasFood = hasFood;
        cache.duration = duration;
        cache.valid = true;
        return cache;
    }

    /** 找出营养值最高的一份食物，空桶返回 -1。 */
    private static int findBestFood(FoodBoxContainer container) {
        int bestSlot = -1;
        double bestValue = 0.0D;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!FoodBoxContainer.isFood(stack)) {
                continue;
            }
            double value = NutritionCalculator.calculate(stack);
            if (value > bestValue) {
                bestValue = value;
                bestSlot = i;
            }
        }
        return bestSlot;
    }
}
