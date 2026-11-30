package com.ylva.recipe.trait;

import com.ylva.recipe.nutrition.NutritionCalculator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.ForgeMod;
import com.ylva.recipe.attribute.NutritionAttributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 其它模组食物的预设词条。
 *
 * <p>解析顺序：关键词命中 → 标签预设（含随机池）→ 数值兜底，最后按营养值分档调整。
 * 只处理「没有配置、也推导不出词条」的食物，配方推导有结果时不会走到这里。</p>
 */
public final class FallbackTraits {
    /** 营养值分档阈值。 */
    private static final double TIER_THIN = 10.0D;
    private static final double TIER_RICH = 40.0D;
    private static final double TIER_DENSE = 25.0D;
    private static final int MAX_LEVEL = 6;
    private static final int POOL_MAX_LEVEL = 3;

    private static final TagKey<Item> COOKED_MEAT = TagKey.create(Registries.ITEM,
            new ResourceLocation("c", "foods/cooked_meat"));
    private static final TagKey<Item> RAW_MEAT = TagKey.create(Registries.ITEM,
            new ResourceLocation("c", "foods/raw_meat"));
    private static final TagKey<Item> VEGETABLE = TagKey.create(Registries.ITEM,
            new ResourceLocation("c", "foods/vegetable"));
    private static final TagKey<Item> FRUIT = TagKey.create(Registries.ITEM,
            new ResourceLocation("c", "foods/fruit"));
    private static final TagKey<Item> BREAD = TagKey.create(Registries.ITEM,
            new ResourceLocation("c", "foods/bread"));
    private static final TagKey<Item> SOUP = TagKey.create(Registries.ITEM,
            new ResourceLocation("c", "foods/soup"));
    private static final TagKey<Item> SWEETS = TagKey.create(Registries.ITEM,
            new ResourceLocation("c", "foods/sweets"));

    private static final Map<ResourceLocation, List<DishTrait>> CACHE = new ConcurrentHashMap<>();

    private FallbackTraits() {
    }

    /** 标签预设：主词条可被关键词替换，次要词条始终保留。 */
    private record Preset(TagKey<Item> tag, List<DishTrait> main, List<DishTrait> secondary,
                          List<Attribute> pool, int draw) {
    }

    /** 注册名关键词：稀有特征，命中后替换主词条；一个关键词可以携带多条词条。 */
    private record Keyword(String key, List<DishTrait> traits) {
    }

    private static final List<Preset> PRESETS = List.of(
            new Preset(
                    COOKED_MEAT,
                    List.of(trait(Attributes.ATTACK_DAMAGE, 4)),
                    List.of(trait(Attributes.MAX_HEALTH, 2)),
                    List.of(Attributes.ATTACK_SPEED, Attributes.MOVEMENT_SPEED, Attributes.ATTACK_KNOCKBACK),
                    1
            ),
            new Preset(
                    RAW_MEAT,
                    List.of(trait(Attributes.ATTACK_DAMAGE, 2)),
                    List.of(trait(Attributes.MOVEMENT_SPEED, -1)),
                    List.of(Attributes.ATTACK_SPEED, NutritionAttributes.SUBMERGED_MINING_SPEED.get()),
                    1
            ),
            new Preset(
                    VEGETABLE,
                    List.of(trait(NutritionAttributes.SUBMERGED_MINING_SPEED.get(), 2)),
                    List.of(trait(Attributes.MOVEMENT_SPEED, 1)),
                    List.of(NutritionAttributes.BLOCK_BREAK_SPEED.get(), Attributes.LUCK),
                    1
            ),
            new Preset(
                    FRUIT,
                    List.of(trait(Attributes.ATTACK_SPEED, 2)),
                    List.of(trait(Attributes.LUCK, 1)),
                    List.of(NutritionAttributes.SUBMERGED_MINING_SPEED.get(), NutritionAttributes.BLOCK_BREAK_SPEED.get()),
                    1
            ),
            new Preset(
                    BREAD,
                    List.of(trait(NutritionAttributes.BLOCK_BREAK_SPEED.get(), 2), trait(Attributes.ARMOR, 1)),
                    List.of(trait(Attributes.ATTACK_DAMAGE, 1)),
                    List.of(Attributes.ATTACK_SPEED, Attributes.MOVEMENT_SPEED, Attributes.ATTACK_KNOCKBACK),
                    1
            ),
            new Preset(
                    SOUP,
                    List.of(trait(Attributes.MAX_HEALTH, 3)),
                    List.of(trait(NutritionAttributes.SUBMERGED_MINING_SPEED.get(), 1)),
                    List.of(Attributes.MOVEMENT_SPEED, Attributes.ATTACK_SPEED, Attributes.LUCK),
                    1
            ),
            new Preset(
                    SWEETS,
                    List.of(trait(Attributes.LUCK, 2)),
                    List.of(trait(Attributes.MAX_HEALTH, 1)),
                    List.of(Attributes.MOVEMENT_SPEED, Attributes.ATTACK_SPEED),
                    1
            )
    );

    private static final List<Keyword> KEYWORDS = List.of(
            keyword("warden", "有益听力", Attributes.ARMOR, 7),
            keyword("dragon", "龙", Attributes.MAX_HEALTH, 11),
            keyword("wither", "黑色香油", NutritionAttributes.SUBMERGED_MINING_SPEED.get(), 5),
            keyword("elder_guardian", "高级鱼排", Attributes.MOVEMENT_SPEED, 6),
            keyword("nether_star", "下界之星", Attributes.LUCK, 5),
            keyword("cannoli", "恶龙牌超甜奶油", NutritionAttributes.BLOCK_BREAK_SPEED.get(), 21),
            new Keyword("chimera", List.of(
                    labeled(Attributes.ATTACK_SPEED, 14, "跃动野性"),
                    labeled(Attributes.ARMOR_TOUGHNESS, 9, "魔艺祭物")
            )),
            new Keyword("maggot", List.of(
                    labeled(Attributes.MOVEMENT_SPEED, 3, "爆浆口感"),
                    labeled(Attributes.MAX_HEALTH, -5, "好恶心啊")
            )),
            keyword("eggplant", "青井妖精", ForgeMod.STEP_HEIGHT_ADDITION.get(), 5),
            keyword("bug", "异种蛋白", NutritionAttributes.SUBMERGED_MINING_SPEED.get(), -1),
            keyword("nether", "下界风味", Attributes.KNOCKBACK_RESISTANCE, 3),
            keyword("enchanted", "精神食粮", NutritionAttributes.SNEAKING_SPEED.get(), 4),
            keyword("golden", "金", Attributes.ARMOR, 5),
            new Keyword("chocolate", List.of(
                    labeled(Attributes.ATTACK_KNOCKBACK, 3, "神经兴奋"),
                    labeled(Attributes.MOVEMENT_SPEED, 5, "能量充足")
            )),
            new Keyword("ascension", List.of(
                    labeled(Attributes.ATTACK_DAMAGE, 10, "亚当"),
                    labeled(Attributes.MOVEMENT_SPEED, 10, "夏娃"),
                    labeled(NutritionAttributes.SAFE_FALL_DISTANCE.get(), -10, "该隐"),
                    labeled(Attributes.MAX_HEALTH, 10, "亚伯"),
                    labeled(Attributes.ARMOR_TOUGHNESS, 10, "挪亚"),
                    labeled(NutritionAttributes.BLOCK_BREAK_SPEED.get(), 10, "亚伯拉罕"),
                    labeled(Attributes.ATTACK_KNOCKBACK, 10, "雅各"),
                    labeled(ForgeMod.STEP_HEIGHT_ADDITION.get(), 10, "约瑟"),
                    labeled(Attributes.LUCK, 10, "摩西")
            )),
            keyword("poison", "毒害", Attributes.ATTACK_SPEED, -4),
            keyword("unholy", "亵渎", Attributes.MOVEMENT_SPEED, -5),
            new Keyword("goodberry", List.of(
                    labeled(NutritionAttributes.BLOCK_BREAK_SPEED.get(), 3, "天赐"),
                    labeled(Attributes.ATTACK_KNOCKBACK, 2, "怡口")
            )),
            keyword("hydra", "生生不息", Attributes.MAX_HEALTH, 8),
            new Keyword("apocalyptium", List.of(
                    labeled(Attributes.ATTACK_DAMAGE, 6, "圣父"),
                    labeled(Attributes.ARMOR, 6, "圣子"),
                    labeled(Attributes.ATTACK_SPEED, 6, "圣灵")
            )),
            new Keyword("orcas", List.of(
                    labeled(NutritionAttributes.SUBMERGED_MINING_SPEED.get(), 4, "鲸霸天下"),
                    labeled(Attributes.ATTACK_KNOCKBACK, 3, "杀鲸霸拳")
            )),
            keyword("eden", "伊甸", ForgeMod.STEP_HEIGHT_ADDITION.get(), 6),
            new Keyword("ice_cream", List.of(
                    labeled(NutritionAttributes.BLOCK_BREAK_SPEED.get(), 4, "冰凉"),
                    labeled(Attributes.MOVEMENT_SPEED, 3, "解暑")
            )),
            keyword("shrimp", "虾", Attributes.ARMOR, 2),
            keyword("sashimi", "优雅", Attributes.MOVEMENT_SPEED, 3),
            keyword("popsicle", "凉爽", Attributes.MOVEMENT_SPEED, 5),
            keyword("ruby", "赤红如血", Attributes.MAX_HEALTH, 6)
    );

    private static Keyword keyword(String key, String label, Attribute attribute, int level) {
        return new Keyword(key, List.of(labeled(attribute, level, label)));
    }

    private static DishTrait labeled(Attribute attribute, int level, String label) {
        return new DishTrait(attribute, level, false, false, label, 0L);
    }

    private static DishTrait trait(Attribute attribute, int level) {
        return new DishTrait(attribute, level, false);
    }

    /** 带缓存的查询入口；配置或推导有结果时不会调用这里。 */
    public static List<DishTrait> cached(ResourceLocation itemId) {
        List<DishTrait> cached = CACHE.get(itemId);
        if (cached != null) {
            return cached;
        }
        List<DishTrait> resolved = resolve(itemId);
        // 空结果不缓存：非食物与无词条物品数量远多于食物，没必要长期占用内存
        if (!resolved.isEmpty()) {
            CACHE.put(itemId, resolved);
        }
        return resolved;
    }

    /** 配方或配置变化后清空缓存。 */
    public static void invalidate() {
        CACHE.clear();
    }

    private static List<DishTrait> resolve(ResourceLocation itemId) {
        Item item = BuiltInRegistries.ITEM.get(itemId);
        if (item == null) {
            return List.of();
        }
        ItemStack stack = new ItemStack(item);
        FoodProperties food = item.getFoodProperties();
        if (food == null) {
            return List.of();
        }

        double nutrition = NutritionCalculator.calculate(food);
        Preset preset = findPreset(stack);
        Keyword keyword = findKeyword(itemId);

        List<DishTrait> traits;
        if (keyword != null) {
            traits = new ArrayList<>(keyword.traits());
            if (preset != null) {
                traits.addAll(preset.secondary());
            }
        } else if (preset != null) {
            traits = new ArrayList<>(preset.main());
            traits.addAll(preset.secondary());
            traits.addAll(drawPool(preset, itemId, nutrition));
        } else {
            traits = statFallback(nutrition);
        }

        return adjust(traits, nutrition);
    }

    /** 注册名包含关键词即命中，多个命中取最长的那个。 */
    private static Keyword findKeyword(ResourceLocation itemId) {
        String path = itemId.getPath();
        Keyword best = null;
        for (Keyword keyword : KEYWORDS) {
            if (path.contains(keyword.key()) && (best == null || keyword.key().length() > best.key().length())) {
                best = keyword;
            }
        }
        return best;
    }

    private static Preset findPreset(ItemStack stack) {
        for (Preset preset : PRESETS) {
            if (stack.is(preset.tag())) {
                return preset;
            }
        }
        return null;
    }

    /** 确定性抽取：同一种食物永远得到同一组池词条，保证可堆叠。 */
    private static List<DishTrait> drawPool(Preset preset, ResourceLocation itemId, double nutrition) {
        if (preset.pool().isEmpty() || preset.draw() <= 0) {
            return List.of();
        }
        RandomSource random = RandomSource.create(itemId.toString().hashCode());
        int level = Math.min(POOL_MAX_LEVEL, 1 + (int) (nutrition / 8.0D));

        List<DishTrait> result = new ArrayList<>();
        for (int i = 0; i < preset.draw(); i++) {
            Attribute attribute = preset.pool().get(random.nextInt(preset.pool().size()));
            result.add(new DishTrait(attribute, Math.max(1, level), false));
        }
        return result;
    }

    /** 没有任何标签时的数值兜底，保证不会空手而归。 */
    private static List<DishTrait> statFallback(double nutrition) {
        int level = Math.max(1, Math.min(MAX_LEVEL, (int) Math.round(nutrition / 3.0D)));
        List<DishTrait> traits = new ArrayList<>();
        traits.add(trait(Attributes.ATTACK_DAMAGE, level));
        if (nutrition >= 15.0D) {
            traits.add(trait(Attributes.MAX_HEALTH, Math.max(1, level / 2)));
        }
        return traits;
    }

    /** 按营养值分档调整；带名称的关键词词条原样保留，不参与增减。 */
    private static List<DishTrait> adjust(List<DishTrait> traits, double nutrition) {
        List<DishTrait> fixed = new ArrayList<>();
        List<DishTrait> flexible = new ArrayList<>();
        for (DishTrait trait : traits) {
            if (trait.label().isEmpty()) {
                flexible.add(trait);
            } else {
                fixed.add(trait);
            }
        }

        List<DishTrait> result = new ArrayList<>(fixed.size() + flexible.size());
        result.addAll(fixed);
        result.addAll(adjustFlexible(flexible, nutrition));
        return result;
    }

    private static List<DishTrait> adjustFlexible(List<DishTrait> traits, double nutrition) {
        if (traits.isEmpty()) {
            return List.of();
        }

        if (nutrition < TIER_THIN) {
            List<DishTrait> result = new ArrayList<>(traits.size());
            for (DishTrait trait : traits) {
                int level = trait.level();
                if (level > 0) {
                    level = Math.max(1, level - 1);
                }
                result.add(new DishTrait(trait.attribute(), level, trait.special(), trait.bonus(),
                        trait.label(), trait.expiresAt()));
            }
            return result;
        }

        if (nutrition <= TIER_DENSE) {
            return traits;
        }

        // 浓郁与极浓档都压缩词条数量；浓郁档额外提升 50%，极浓档等级保持原样（7+ 不封顶）
        return removeLowestAndBoost(traits, nutrition <= TIER_RICH);
    }

    /**
     * 移除等级最低的一条，避免高营养 + 关键词替换后只剩单条词条。
     *
     * @param boost true 时其余词条 ×1.5 并封顶 {@link #MAX_LEVEL}
     */
    private static List<DishTrait> removeLowestAndBoost(List<DishTrait> traits, boolean boost) {
        if (traits.size() <= 1) {
            return traits;
        }
        int lowestIndex = 0;
        for (int i = 1; i < traits.size(); i++) {
            if (traits.get(i).level() < traits.get(lowestIndex).level()) {
                lowestIndex = i;
            }
        }
        List<DishTrait> result = new ArrayList<>(traits.size() - 1);
        for (int i = 0; i < traits.size(); i++) {
            if (i == lowestIndex) {
                continue;
            }
            DishTrait trait = traits.get(i);
            int level = trait.level();
            if (boost && level > 0) {
                level = Math.min(MAX_LEVEL, (int) Math.round(level * 1.5D));
            }
            result.add(new DishTrait(trait.attribute(), level, trait.special(), trait.bonus(),
                    trait.label(), trait.expiresAt()));
        }
        return result;
    }
}
