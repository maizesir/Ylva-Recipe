package com.ylva.recipe.trait;

import com.ylva.recipe.nutrition.NutritionCalculator;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
            ResourceLocation.fromNamespaceAndPath("c", "foods/cooked_meat"));
    private static final TagKey<Item> RAW_MEAT = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "foods/raw_meat"));
    private static final TagKey<Item> VEGETABLE = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "foods/vegetable"));
    private static final TagKey<Item> FRUIT = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "foods/fruit"));
    private static final TagKey<Item> BREAD = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "foods/bread"));
    private static final TagKey<Item> SOUP = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "foods/soup"));
    private static final TagKey<Item> SWEETS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "foods/sweets"));

    private static final Map<ResourceLocation, List<DishTrait>> CACHE = new ConcurrentHashMap<>();

    private FallbackTraits() {
    }

    /** 标签预设：主词条可被关键词替换，次要词条始终保留。 */
    private record Preset(TagKey<Item> tag, List<DishTrait> main, List<DishTrait> secondary,
                          List<Holder<Attribute>> pool, int draw) {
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
                    List.of(Attributes.ATTACK_SPEED, Attributes.SUBMERGED_MINING_SPEED),
                    1
            ),
            new Preset(
                    VEGETABLE,
                    List.of(trait(Attributes.SUBMERGED_MINING_SPEED, 2)),
                    List.of(trait(Attributes.MOVEMENT_SPEED, 1)),
                    List.of(Attributes.BLOCK_BREAK_SPEED, Attributes.LUCK),
                    1
            ),
            new Preset(
                    FRUIT,
                    List.of(trait(Attributes.ATTACK_SPEED, 2)),
                    List.of(trait(Attributes.LUCK, 1)),
                    List.of(Attributes.SUBMERGED_MINING_SPEED, Attributes.BLOCK_BREAK_SPEED),
                    1
            ),
            new Preset(
                    BREAD,
                    List.of(trait(Attributes.BLOCK_BREAK_SPEED, 2), trait(Attributes.ARMOR, 1)),
                    List.of(trait(Attributes.ATTACK_DAMAGE, 1)),
                    List.of(Attributes.ATTACK_SPEED, Attributes.MOVEMENT_SPEED, Attributes.ATTACK_KNOCKBACK),
                    1
            ),
            new Preset(
                    SOUP,
                    List.of(trait(Attributes.MAX_HEALTH, 3)),
                    List.of(trait(Attributes.SUBMERGED_MINING_SPEED, 1)),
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
            keyword("warden", "ylva_recipe.trait.keyword.warden", Attributes.ARMOR, 7),
            keyword("dragon", "ylva_recipe.trait.keyword.dragon", Attributes.MAX_HEALTH, 11),
            keyword("wither", "ylva_recipe.trait.keyword.wither", Attributes.SUBMERGED_MINING_SPEED, 5),
            keyword("elder_guardian", "ylva_recipe.trait.keyword.elder_guardian", Attributes.MOVEMENT_SPEED, 6),
            keyword("nether_star", "ylva_recipe.trait.keyword.nether_star", Attributes.LUCK, 5),
            keyword("cannoli", "ylva_recipe.trait.keyword.cannoli", Attributes.BLOCK_BREAK_SPEED, 21),
            new Keyword("chimera", List.of(
                    labeled(Attributes.ATTACK_SPEED, 14, "ylva_recipe.trait.keyword.chimera_jump"),
                    labeled(Attributes.ARMOR_TOUGHNESS, 9, "ylva_recipe.trait.keyword.chimera_ritual")
            )),
            new Keyword("maggot", List.of(
                    labeled(Attributes.MOVEMENT_SPEED, 3, "ylva_recipe.trait.keyword.maggot_burst"),
                    labeled(Attributes.MAX_HEALTH, -5, "ylva_recipe.trait.keyword.maggot_gross")
            )),
            keyword("eggplant", "ylva_recipe.trait.keyword.eggplant", Attributes.STEP_HEIGHT, 5),
            keyword("bug", "ylva_recipe.trait.keyword.bug", Attributes.SUBMERGED_MINING_SPEED, -1),
            keyword("nether", "ylva_recipe.trait.keyword.nether", Attributes.KNOCKBACK_RESISTANCE, 3),
            keyword("enchanted", "ylva_recipe.trait.keyword.enchanted", Attributes.SNEAKING_SPEED, 4),
            keyword("golden", "ylva_recipe.trait.keyword.golden", Attributes.ARMOR, 5),
            new Keyword("chocolate", List.of(
                    labeled(Attributes.ATTACK_KNOCKBACK, 3, "ylva_recipe.trait.keyword.chocolate_neuro"),
                    labeled(Attributes.MOVEMENT_SPEED, 5, "ylva_recipe.trait.keyword.chocolate_energy")
            )),
            new Keyword("ascension", List.of(
                    labeled(Attributes.ATTACK_DAMAGE, 10, "ylva_recipe.trait.keyword.ascension_adam"),
                    labeled(Attributes.MOVEMENT_SPEED, 10, "ylva_recipe.trait.keyword.ascension_eve"),
                    labeled(Attributes.SAFE_FALL_DISTANCE, -10, "ylva_recipe.trait.keyword.ascension_cain"),
                    labeled(Attributes.MAX_HEALTH, 10, "ylva_recipe.trait.keyword.ascension_abel"),
                    labeled(Attributes.ARMOR_TOUGHNESS, 10, "ylva_recipe.trait.keyword.ascension_noah"),
                    labeled(Attributes.BLOCK_BREAK_SPEED, 10, "ylva_recipe.trait.keyword.ascension_abraham"),
                    labeled(Attributes.ATTACK_KNOCKBACK, 10, "ylva_recipe.trait.keyword.ascension_jacob"),
                    labeled(Attributes.STEP_HEIGHT, 10, "ylva_recipe.trait.keyword.ascension_joseph"),
                    labeled(Attributes.LUCK, 10, "ylva_recipe.trait.keyword.ascension_moses")
            )),
            keyword("poison", "ylva_recipe.trait.keyword.poison", Attributes.ATTACK_SPEED, -4),
            keyword("unholy", "ylva_recipe.trait.keyword.unholy", Attributes.MOVEMENT_SPEED, -5),
            new Keyword("goodberry", List.of(
                    labeled(Attributes.BLOCK_BREAK_SPEED, 3, "ylva_recipe.trait.keyword.goodberry_gift"),
                    labeled(Attributes.ATTACK_KNOCKBACK, 2, "ylva_recipe.trait.keyword.goodberry_taste")
            )),
            keyword("hydra", "ylva_recipe.trait.keyword.hydra", Attributes.MAX_HEALTH, 8),
            new Keyword("apocalyptium", List.of(
                    labeled(Attributes.ATTACK_DAMAGE, 6, "ylva_recipe.trait.keyword.apocalyptium_father"),
                    labeled(Attributes.ARMOR, 6, "ylva_recipe.trait.keyword.apocalyptium_son"),
                    labeled(Attributes.ATTACK_SPEED, 6, "ylva_recipe.trait.keyword.apocalyptium_spirit")
            )),
            new Keyword("orcas", List.of(
                    labeled(Attributes.SUBMERGED_MINING_SPEED, 4, "ylva_recipe.trait.keyword.orcas_whale"),
                    labeled(Attributes.ATTACK_KNOCKBACK, 3, "ylva_recipe.trait.keyword.orcas_fist")
            )),
            keyword("eden", "ylva_recipe.trait.keyword.eden", Attributes.STEP_HEIGHT, 6),
            new Keyword("ice_cream", List.of(
                    labeled(Attributes.BLOCK_BREAK_SPEED, 4, "ylva_recipe.trait.keyword.ice_cream_cool"),
                    labeled(Attributes.MOVEMENT_SPEED, 3, "ylva_recipe.trait.keyword.ice_cream_heat")
            )),
            keyword("shrimp", "ylva_recipe.trait.keyword.shrimp", Attributes.ARMOR, 2),
            keyword("sashimi", "ylva_recipe.trait.keyword.sashimi", Attributes.MOVEMENT_SPEED, 3),
            keyword("popsicle", "ylva_recipe.trait.keyword.popsicle", Attributes.MOVEMENT_SPEED, 5),
            keyword("ruby", "ylva_recipe.trait.keyword.ruby", Attributes.MAX_HEALTH, 6)
    );

    private static Keyword keyword(String key, String label, Holder<Attribute> attribute, int level) {
        return new Keyword(key, List.of(labeled(attribute, level, label)));
    }

    private static DishTrait labeled(Holder<Attribute> attribute, int level, String label) {
        return new DishTrait(attribute, level, false, false, label, 0L);
    }

    private static DishTrait trait(Holder<Attribute> attribute, int level) {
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
        FoodProperties food = stack.get(DataComponents.FOOD);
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
            Holder<Attribute> attribute = preset.pool().get(random.nextInt(preset.pool().size()));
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
