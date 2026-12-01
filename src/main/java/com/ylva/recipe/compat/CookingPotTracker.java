package com.ylva.recipe.compat;

import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 记录厨锅里最近一次放入的食材。
 *
 * <p>厨锅在烹饪完成时会消耗输入，取餐时已经读不到原料，
 * 所以在 {@code inventoryChanged} 里持续记录，取餐时按位置取回。</p>
 *
 * <p>键必须带维度：用 {@link GlobalPos} 而不是裸 {@code BlockPos}。
 * 否则下界、末地与主世界同坐标的厨锅会共用一条记录，
 * 取餐时会拿到别处那口锅的食材，串出不存在的词条。</p>
 *
 * <p>表必须有界：方块位置理论上是无限的（玩家可以到处摆锅），
 * 按「最久未使用」淘汰，容量远大于实际同时存在的厨锅数量。</p>
 */
public final class CookingPotTracker {
    /** 记录上限；超出后淘汰最久未访问的条目。 */
    private static final int MAX_ENTRIES = 1024;

    private static final Map<GlobalPos, List<ItemStack>> INPUTS =
            Collections.synchronizedMap(new BoundedMap());

    private CookingPotTracker() {
    }

    /** 访问顺序的 LinkedHashMap，超过上限自动丢弃最久未用的条目。 */
    private static final class BoundedMap extends LinkedHashMap<GlobalPos, List<ItemStack>> {
        private static final long serialVersionUID = 1L;

        private BoundedMap() {
            super(256, 0.75F, true);
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<GlobalPos, List<ItemStack>> eldest) {
            return size() > MAX_ENTRIES;
        }
    }

    public static void remember(GlobalPos pos, List<ItemStack> inputs) {
        INPUTS.put(pos, List.copyOf(inputs));
    }

    /** 只读取最近一次记录的食材，不移除记录，便于取餐的多条路径复用。 */
    public static List<ItemStack> get(GlobalPos pos) {
        List<ItemStack> inputs = INPUTS.get(pos);
        return inputs == null ? List.of() : inputs;
    }

    public static List<ItemStack> take(GlobalPos pos) {
        List<ItemStack> inputs = INPUTS.remove(pos);
        return inputs == null ? List.of() : inputs;
    }

    public static void forget(GlobalPos pos) {
        INPUTS.remove(pos);
    }
}
