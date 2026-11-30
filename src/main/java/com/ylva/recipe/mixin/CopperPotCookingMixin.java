package com.ylva.recipe.mixin;

import com.ylva.recipe.trait.CraftedTraits;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * 矿工乐事铜锅的成品装饰。
 *
 * <p>铜锅用 {@code ItemStackHandler} 而不是 {@code Container}，{@code setStackInSlot}
 * 不会触发 {@code SyncedBlockEntity.inventoryChanged}，取餐槽也是 {@code SlotItemHandler}
 * 而非原版 {@code ResultSlot}，两条常规写入路径都覆盖不到。</p>
 *
 * <p>这里在 {@code cookingTick} 末尾检查成品槽：产物是食物且还没有词条时，
 * 用输入槽 0~3 的食材补写一次。此时输入刚被消耗但尚未清空，能拿到真实食材。</p>
 *
 * <p>反射结果缓存一次：{@code cookingTick} 每 tick 每个铜锅都会走到这里，
 * 每次重新 {@code getDeclaredField} / {@code getMethod} 在多锅场景下是纯浪费。</p>
 */
@Pseudo
@Mixin(targets = "com.sammy.minersdelight.content.block.copper_pot.CopperPotBlockEntity", remap = false)
public abstract class CopperPotCookingMixin {
    /** 铜锅的成品展示槽，与 CopperPotBlockEntity.MEAL_DISPLAY_SLOT 保持一致。 */
    private static final int MEAL_SLOT = 4;

    private static Field ylva$inventoryField;
    private static Method ylva$getStack;
    private static boolean ylva$resolved;

    @Inject(method = "cookingTick", at = @At("TAIL"))
    private static void ylva$decorateMeal(Level level, BlockPos pos, BlockState state,
                                          @Coerce Object cookingPot, CallbackInfo ci) {
        if (!ylva$resolve(cookingPot)) {
            return;
        }
        try {
            Object inventory = ylva$inventoryField.get(cookingPot);
            if (inventory == null) {
                return;
            }

            ItemStack meal = (ItemStack) ylva$getStack.invoke(inventory, MEAL_SLOT);
            if (meal.isEmpty() || meal.getItem().getFoodProperties() == null || CraftedTraits.read(meal) != null) {
                return;
            }

            List<ItemStack> inputs = new ArrayList<>(MEAL_SLOT);
            for (int i = 0; i < MEAL_SLOT; i++) {
                inputs.add((ItemStack) ylva$getStack.invoke(inventory, i));
            }
            CraftedTraits.write(meal, CraftedTraits.sum(inputs));
        } catch (ReflectiveOperationException | ClassCastException ignored) {
            // 结构不匹配时静默跳过，不影响烹饪
        }
    }

    /** 只解析一次；结构不匹配时记住失败，避免每 tick 重复抛异常。 */
    private static boolean ylva$resolve(Object cookingPot) {
        if (ylva$resolved) {
            return ylva$inventoryField != null;
        }
        ylva$resolved = true;
        try {
            Field field = cookingPot.getClass().getDeclaredField("inventory");
            field.setAccessible(true);
            Object inventory = field.get(cookingPot);
            if (inventory == null) {
                return false;
            }
            Method getStack = inventory.getClass().getMethod("getStackInSlot", int.class);
            ylva$inventoryField = field;
            ylva$getStack = getStack;
            return true;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }
}
