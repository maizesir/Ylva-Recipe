package com.ylva.recipe.nutrition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 玩家营养值的明细队列。
 *
 * <p>条目按进食顺序排列：先吃下的食物排在最前，消耗时也从最前开始扣，
 * 后吃下的食物只有在前面的条目清空后才会被消耗。</p>
 *
 * <p>累计值随队列一起维护：{@link #total()} 每 tick 都会被查询，
 * 逐一累加明细会让这个查询退化成 O(n)。</p>
 */
public final class NutritionData {
    public static final Codec<NutritionData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            NutritionEntry.CODEC.listOf().fieldOf("entries").forGetter(NutritionData::entries)
    ).apply(instance, NutritionData::new));

    private static final double EPSILON = 1.0E-6D;

    private final List<NutritionEntry> entries;
    private double total;

    public NutritionData() {
        this(List.of());
    }

    public NutritionData(List<NutritionEntry> entries) {
        this.entries = new ArrayList<>(entries.size());
        double sum = 0.0D;
        for (NutritionEntry entry : entries) {
            if (entry.amount() > EPSILON) {
                this.entries.add(entry);
                sum += entry.amount();
            }
        }
        this.total = sum;
    }

    /** 只读明细，顺序为先吃下的在前。 */
    public List<NutritionEntry> entries() {
        return Collections.unmodifiableList(entries);
    }

    public double total() {
        return total;
    }

    /**
     * 追加一份贡献；与队尾同来源且词条快照一致时合并，
     * 避免同一食物连续进食产生碎片，同时保证不同食材做出的成品不会混为一谈。
     */
    public void add(ResourceLocation source, double amount, Map<String, Integer> traits) {
        if (amount <= EPSILON) {
            return;
        }
        int lastIndex = entries.size() - 1;
        if (lastIndex >= 0) {
            NutritionEntry last = entries.get(lastIndex);
            if (last.source().equals(source) && last.traits().equals(traits)) {
                entries.set(lastIndex, new NutritionEntry(source, last.amount() + amount, traits));
                total += amount;
                return;
            }
        }
        entries.add(new NutritionEntry(source, amount, traits));
        total += amount;
    }

    /** 从先吃下的开始扣减，返回实际扣除的数量。 */
    public double consume(double amount) {
        if (amount <= EPSILON || entries.isEmpty()) {
            return 0.0D;
        }

        double remaining = amount;
        double removed = 0.0D;
        int cleared = 0;
        int size = entries.size();

        while (cleared < size && remaining > EPSILON) {
            NutritionEntry first = entries.get(cleared);
            if (first.amount() > remaining) {
                entries.set(cleared, new NutritionEntry(first.source(), first.amount() - remaining, first.traits()));
                removed += remaining;
                remaining = 0.0D;
                break;
            }
            removed += first.amount();
            remaining -= first.amount();
            cleared++;
        }

        // 一次清掉已吃完的前缀，避免逐条 remove(0) 反复搬移整个 ArrayList
        if (cleared > 0) {
            entries.subList(0, cleared).clear();
        }
        total = Math.max(0.0D, total - removed);
        return amount - remaining;
    }

    /**
     * 上限降低时，从最后吃下的开始削减。
     *
     * <p>只有登录、重生与改配置会走到这里，直接用明细重新求和即可；
     * 原地累加的 total 与重新求和可能差最后一位，用它判断边界会留下 1e-15 的残值。</p>
     */
    public void trimTo(double max) {
        double excess = sumEntries() - max;
        if (excess <= EPSILON) {
            return;
        }

        int keep = entries.size();
        while (keep > 0 && excess > EPSILON) {
            NutritionEntry last = entries.get(keep - 1);
            if (last.amount() > excess) {
                entries.set(keep - 1, new NutritionEntry(last.source(), last.amount() - excess, last.traits()));
                excess = 0.0D;
                break;
            }
            excess -= last.amount();
            keep--;
        }

        if (keep < entries.size()) {
            entries.subList(keep, entries.size()).clear();
        }
        // 削减后与明细重新对齐，避免累计值带着误差继续参与后续判断
        total = sumEntries();
    }

    private double sumEntries() {
        double sum = 0.0D;
        for (NutritionEntry entry : entries) {
            sum += entry.amount();
        }
        return sum;
    }

    /** 按来源汇总剩余营养值，供后续机制查询。 */
    public double amountFrom(ResourceLocation source) {
        double total = 0.0D;
        for (NutritionEntry entry : entries) {
            if (entry.source().equals(source)) {
                total += entry.amount();
            }
        }
        return total;
    }
}
