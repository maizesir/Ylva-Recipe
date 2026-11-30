package com.ylva.recipe.mixin;

import com.ylva.recipe.attribute.NutritionAttributes;
import com.ylva.recipe.compat.CookingPotTracker;
import com.ylva.recipe.trait.CraftedTraits;
import com.ylva.recipe.trait.DishTrait;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 记录厨锅输入，并在成品进入结果槽时写入词条。
 *
 * <p>写在「成品入槽」阶段而不是「取餐」阶段：Shift 快速移动会先复制槽内物品再移除，
 * 取餐时再写组件已经来不及，只有让槽内成品本身带组件才能保证两种取餐方式一致。</p>
 *
 * <p>目标类不在编译依赖中，字段与方法全部通过反射访问。</p>
 */
@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.common.block.entity.SyncedBlockEntity", remap = false)
public abstract class SyncedBlockEntityMixin {
    private static final int INPUT_SLOTS = 6;
    private static final int MEAL_SLOT = 6;
    private static final String COOKING_POT =
            "vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity";
    private static final String WOK_LABEL = "锅气";
    private static final String WOK_FLAG = "ylva_wok_rolled";
    private static final double WOK_CHANCE = 0.1D;
    private static final long WOK_DURATION_MS = 180_000L;

    @Inject(method = "inventoryChanged", at = @At("HEAD"))
    private void ylva$onInventoryChanged(CallbackInfo ci) {
        Object self = this;
        if (!COOKING_POT.equals(self.getClass().getName())) {
            return;
        }
        if (!(self instanceof BlockEntity blockEntity)) {
            return;
        }

        // 维度 + 坐标作为键：不同维度同坐标的厨锅不能共用记录
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }
        GlobalPos potPos = GlobalPos.of(level.dimension(), blockEntity.getBlockPos());

        List<ItemStack> inputs = readSlots(self, 0, INPUT_SLOTS);
        if (!inputs.isEmpty()) {
            CookingPotTracker.remember(potPos, inputs);
        }

        List<ItemStack> mealSlot = readSlots(self, MEAL_SLOT, 1);
        if (mealSlot.isEmpty()) {
            return;
        }
        ItemStack meal = mealSlot.get(0);
        if (!meal.has(DataComponents.FOOD)) {
            return;
        }

        List<ItemStack> recorded = CookingPotTracker.get(potPos);
        if (recorded.isEmpty()) {
            return;
        }
        decorate(meal, recorded);
    }

    private static void decorate(ItemStack meal, List<ItemStack> inputs) {
        List<DishTrait> merged = new ArrayList<>(CraftedTraits.sum(inputs));

        List<DishTrait> existing = CraftedTraits.read(meal);
        if (existing != null) {
            for (DishTrait trait : existing) {
                if (trait.bonus()) {
                    merged.add(trait);
                }
            }
        }

        // 每份成品只掷一次锅气，避免输入槽变化时重复触发
        if (!wokRolled(meal)) {
            markWokRolled(meal);
            if (ThreadLocalRandom.current().nextDouble() < WOK_CHANCE) {
                merged.add(new DishTrait(
                        NutritionAttributes.NUTRITION_BOOST,
                        1,
                        true,
                        true,
                        WOK_LABEL,
                        System.currentTimeMillis() + WOK_DURATION_MS
                ));
            }
        }

        CraftedTraits.writeForce(meal, merged);
    }

    private static boolean wokRolled(ItemStack meal) {
        CustomData data = meal.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(WOK_FLAG);
    }

    private static void markWokRolled(ItemStack meal) {
        CustomData.update(DataComponents.CUSTOM_DATA, meal, tag -> tag.putBoolean(WOK_FLAG, true));
    }

    /** 反射读取槽内物品；返回的是槽内引用，改动会直接反映到方块实体。 */
    private static List<ItemStack> readSlots(Object blockEntity, int start, int count) {
        try {
            Field inventoryField = blockEntity.getClass().getDeclaredField("inventory");
            inventoryField.setAccessible(true);
            Object handler = inventoryField.get(blockEntity);
            if (handler == null) {
                return List.of();
            }

            Method getSlots = handler.getClass().getMethod("getSlots");
            Method getStackInSlot = handler.getClass().getMethod("getStackInSlot", int.class);
            int slots = (int) getSlots.invoke(handler);
            int limit = Math.min(start + count, slots);

            List<ItemStack> result = new ArrayList<>();
            for (int i = start; i < limit; i++) {
                Object value = getStackInSlot.invoke(handler, i);
                if (value instanceof ItemStack stack && !stack.isEmpty()) {
                    result.add(stack);
                }
            }
            return result;
        } catch (ReflectiveOperationException | ClassCastException exception) {
            return List.of();
        }
    }
}
