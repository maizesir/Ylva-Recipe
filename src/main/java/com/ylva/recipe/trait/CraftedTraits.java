package com.ylva.recipe.trait;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 成品词条快照。
 *
 * <p>制作时把实际使用食材的词条求和，写入成品的 NBT；
 * 同一食物用不同食材做出来会带有不同词条。</p>
 *
 * <p>存储格式为列表，每条包含属性、等级、额外标记、自定义名称与过期时间，
 * 同时兼容旧版本的「属性 → 等级」映射格式。</p>
 */
public final class CraftedTraits {
    private static final String KEY = "ylva_traits";

    private CraftedTraits() {
    }

    /** 把词条写入成品；产物在配置中有完整定义时不覆盖。 */
    public static void write(ItemStack stack, List<DishTrait> traits) {
        writeInternal(stack, traits, false);
    }

    /** 强制写入，用于「额外」词条（基础食材也需要携带）。 */
    public static void writeForce(ItemStack stack, List<DishTrait> traits) {
        writeInternal(stack, traits, true);
    }

    private static void writeInternal(ItemStack stack, List<DishTrait> traits, boolean force) {
        if (stack.isEmpty() || traits.isEmpty()) {
            return;
        }
        if (!force) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (TraitConfig.hasFixedTraits(itemId)) {
                return;
            }
        }
        stack.getOrCreateTag().put(KEY, toTag(traits));
    }

    /** 追加一条额外词条；保留物品原有的基础词条，同名额外词条先移除避免叠加。 */
    public static void appendBonus(ItemStack stack, Attribute attribute, int level,
                                   String label, long expiresAt) {
        if (stack.isEmpty()) {
            return;
        }
        List<DishTrait> existing = read(stack);
        List<DishTrait> merged;
        if (existing != null) {
            merged = new ArrayList<>(existing);
        } else {
            // 没有词条时，以物品的默认词条为基础，避免只剩额外词条
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            merged = new ArrayList<>(TraitConfig.traitsFor(itemId));
        }
        merged.removeIf(trait -> trait.bonus() && trait.label().equals(label));
        merged.add(new DishTrait(attribute, level, true, true, label, expiresAt));
        writeForce(stack, merged);
    }

    private static ListTag toTag(List<DishTrait> traits) {
        ListTag list = new ListTag();
        for (DishTrait trait : traits) {
            ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(trait.attribute());
            if (id == null) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putString("attr", id.toString());
            entry.putInt("level", trait.level());
            if (trait.bonus()) {
                entry.putBoolean("bonus", true);
            }
            if (!trait.label().isEmpty()) {
                entry.putString("label", trait.label());
            }
            if (trait.expiresAt() > 0L) {
                entry.putLong("expires", trait.expiresAt());
            }
            list.add(entry);
        }
        return list;
    }

    /**
     * 读取成品自带的词条；没有则返回 null。
     *
     * <p>返回的列表是不可变的，调用方可以直接持有。</p>
     */
    public static List<DishTrait> read(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(KEY)) {
            return null;
        }

        Tag raw = tag.get(KEY);
        List<DishTrait> traits;
        if (raw instanceof ListTag list) {
            traits = fromList(list);
        } else if (raw instanceof CompoundTag legacy) {
            traits = fromLegacyMap(legacy);
        } else {
            return null;
        }
        return traits.isEmpty() ? null : List.copyOf(traits);
    }

    private static List<DishTrait> fromList(ListTag list) {
        List<DishTrait> traits = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            Attribute attribute = resolveAttribute(entry.getString("attr"));
            int level = entry.getInt("level");
            if (attribute == null || level == 0) {
                continue;
            }
            boolean bonus = entry.getBoolean("bonus");
            String label = entry.getString("label");
            long expiresAt = entry.contains("expires") ? entry.getLong("expires") : 0L;
            traits.add(new DishTrait(attribute, level, bonus, bonus, label, expiresAt));
        }
        return traits;
    }

    /** 兼容旧格式：属性注册名 → 等级。 */
    private static List<DishTrait> fromLegacyMap(CompoundTag map) {
        List<DishTrait> traits = new ArrayList<>();
        for (String key : map.getAllKeys()) {
            Attribute attribute = resolveAttribute(key);
            if (attribute == null) {
                continue;
            }
            int level = map.getInt(key);
            if (level != 0) {
                traits.add(new DishTrait(attribute, level, false));
            }
        }
        return traits;
    }

    private static Attribute resolveAttribute(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) {
            return null;
        }
        return BuiltInRegistries.ATTRIBUTE.get(location);
    }

    /** 移除成品上已经过期的词条；返回是否发生了改动。全部过期时连同词条一起清掉。 */
    public static boolean purgeExpired(ItemStack stack) {
        List<DishTrait> traits = read(stack);
        if (traits == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        List<DishTrait> valid = new ArrayList<>(traits.size());
        boolean changed = false;
        for (DishTrait trait : traits) {
            if (trait.expired(now)) {
                changed = true;
            } else {
                valid.add(trait);
            }
        }
        if (!changed) {
            return false;
        }

        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return false;
        }
        if (valid.isEmpty()) {
            tag.remove(KEY);
        } else {
            tag.put(KEY, toTag(valid));
        }
        // 没有其它数据时直接摘掉整个 NBT，保证与从未携带词条的普通菜品完全一致（可堆叠）
        if (tag.isEmpty()) {
            stack.setTag(null);
        }
        return true;
    }

    /** 收集一组食材的词条总和；同一属性合并时按最终等级选择最接近的名称。 */
    public static List<DishTrait> sum(Iterable<ItemStack> stacks) {
        Map<Attribute, Integer> totals = new LinkedHashMap<>();
        Map<Attribute, List<TraitLabels.Candidate>> candidates = new LinkedHashMap<>();
        long now = System.currentTimeMillis();

        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            for (DishTrait trait : TraitConfig.traitsFor(stack)) {
                if (trait.expired(now)) {
                    continue;
                }
                totals.merge(trait.attribute(), trait.level(), Integer::sum);
                if (!trait.label().isEmpty()) {
                    candidates.computeIfAbsent(trait.attribute(), key -> new ArrayList<>())
                            .add(new TraitLabels.Candidate(trait.level(), trait.label()));
                }
            }
        }

        List<DishTrait> result = new ArrayList<>(totals.size());
        totals.forEach((attribute, total) -> {
            if (total != 0) {
                result.add(new DishTrait(attribute, total, false, false,
                        TraitLabels.pick(candidates.get(attribute), total), 0L));
            }
        });
        return result;
    }
}
