package com.ylva.recipe.trait;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.compat.ServingItems;
import com.ylva.recipe.config.YlvaConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 词条配置与公式参数的缓存。
 *
 * <p>配置只在加载/重载时解析一次，游戏内查询直接走缓存，避免反复解析字符串。</p>
 *
 * <p>除了配置文件，还会从配方推导复合食物的词条：
 * 农夫乐事的厨锅配方与普通合成配方都会把输入食材的词条按数量求和，
 * 配置中已存在的词条优先。</p>
 */
public final class TraitConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("ylva_recipe");

    private static final ResourceLocation CUTTING_BOARD_TYPE = new ResourceLocation("farmersdelight", "cutting");
    /** 产物继续作为其他配方输入时的最大解析轮数。 */
    private static final int MAX_NESTED_ROUNDS = 4;

    /** 标签为空时猜测物品所用的命名空间。 */
    private static final String[] FALLBACK_NAMESPACES = {"farmersdelight", "minecraft"};

    /** 标签为空时猜测物品所用的名称后缀，例如 c:drinks/milk → milk_bottle。 */
    private static final String[] FALLBACK_SUFFIXES = {"", "_bucket", "_bottle", "_slice"};

    /** 旧配置里写错的生兔肉 ID，解析时自动纠正。 */
    private static final Map<ResourceLocation, ResourceLocation> ITEM_ALIASES = Map.of(
            new ResourceLocation("minecraft", "raw_rabbit"), new ResourceLocation("minecraft", "rabbit")
    );

    /**
     * 1.21 才有的属性 ID 在 1.20.1 不存在，解析时映射到本模组属性或 Forge 属性。
     *
     * <p>这样从 1.21 版本搬过来的配置与存档不会静默丢掉词条。</p>
     */
    private static final Map<ResourceLocation, ResourceLocation> ATTRIBUTE_ALIASES = Map.of(
            new ResourceLocation("minecraft", "player.block_break_speed"),
            new ResourceLocation(YlvaRecipe.MODID, "block_break_speed"),
            new ResourceLocation("minecraft", "player.submerged_mining_speed"),
            new ResourceLocation(YlvaRecipe.MODID, "submerged_mining_speed"),
            new ResourceLocation("minecraft", "player.sneaking_speed"),
            new ResourceLocation(YlvaRecipe.MODID, "sneaking_speed"),
            new ResourceLocation("minecraft", "generic.safe_fall_distance"),
            new ResourceLocation(YlvaRecipe.MODID, "safe_fall_distance"),
            new ResourceLocation("minecraft", "player.entity_interaction_range"),
            new ResourceLocation("forge", "entity_reach"),
            new ResourceLocation("minecraft", "player.block_interaction_range"),
            new ResourceLocation("forge", "block_reach"),
            new ResourceLocation("minecraft", "generic.step_height"),
            new ResourceLocation("forge", "step_height_addition")
    );

    private static volatile Map<ResourceLocation, List<DishTrait>> traits = Map.of();
    private static volatile Map<ResourceLocation, List<DishTrait>> overrides = Map.of();
    private static volatile Map<ResourceLocation, List<DishTrait>> dynamicTraits = Map.of();
    private static volatile Set<Attribute> trackedAttributes = Set.of();

    private static volatile double multiComponentBeta = 0.2D;
    private static volatile int modSmoothCenter = 50;
    private static volatile double modSmoothWidth = 10.0D;
    private static volatile Curve lowMod = new Curve(2.5D, 8.0D, 0.8D, 8.0D, 0.5D);
    private static volatile Curve highMod = new Curve(0.5D, 12.0D, 0.3D, 15.0D, 0.4D);

    private TraitConfig() {
    }

    /**
     * 单条属性的饱和曲线。
     *
     * <p>正向：{@code Rmax * P / (P + Phalf)}；负向：{@code -Rneg * |P| / (|P| + PhalfNeg)}；
     * 结果不会低于 {@code -Rcap}。</p>
     */
    public record Curve(double rmax, double phalf, double rneg, double phalfNeg, double rcap) {
        public double rate(double p) {
            double rate;
            if (p >= 0.0D) {
                rate = rmax * p / (p + phalf);
            } else {
                double abs = -p;
                rate = -rneg * abs / (abs + phalfNeg);
            }
            return Math.max(rate, -rcap);
        }
    }

    public static void reload() {
        Map<ResourceLocation, List<DishTrait>> parsed = new HashMap<>();
        Map<ResourceLocation, List<DishTrait>> parsedOverrides = new HashMap<>();
        Set<Attribute> attributes = new HashSet<>(TraitFlavor.builtinAttributes());

        for (String raw : YlvaConfig.foodTraits()) {
            ParsedTrait parsedTrait = parse(raw);
            if (parsedTrait == null) {
                LOGGER.warn("Skipping invalid food trait entry: {}", raw);
                continue;
            }
            Map<ResourceLocation, List<DishTrait>> target =
                    parsedTrait.override() ? parsedOverrides : parsed;
            target.computeIfAbsent(parsedTrait.item(), key -> new ArrayList<>()).add(parsedTrait.trait());
            attributes.add(parsedTrait.trait().attribute());
        }

        traits = freeze(parsed);
        overrides = freeze(parsedOverrides);
        FallbackTraits.invalidate();
        trackedAttributes = Set.copyOf(attributes);

        multiComponentBeta = YlvaConfig.multiComponentBeta();
        modSmoothCenter = YlvaConfig.modSmoothCenter();
        modSmoothWidth = YlvaConfig.modSmoothWidth();
        lowMod = new Curve(
                YlvaConfig.lowRmax(), YlvaConfig.lowPhalf(), YlvaConfig.lowRneg(),
                YlvaConfig.lowPhalfNeg(), YlvaConfig.lowRcap()
        );
        highMod = new Curve(
                YlvaConfig.highRmax(), YlvaConfig.highPhalf(), YlvaConfig.highRneg(),
                YlvaConfig.highPhalfNeg(), YlvaConfig.highRcap()
        );
    }

    /**
     * 扫描配方，把输入食材的词条按数量求和，作为产物的词条。
     *
     * <p>遍历所有配方（跳过 {@code isSpecial()} 的动态配方），不限定配方类型，
     * 因此模组自定义的烹饪/切割/合成机器都能参与推导。
     * 产物必须是食物、会被砧板切开的方块食物，或分盘方块，否则忽略。
     * 配置文件中已有的词条优先，不会被覆盖；支持产物继续作为其他配方输入的嵌套情况。</p>
     */
    public static void rebuildDynamicTraits(RecipeManager recipeManager) {
        ServingItems.rebuild();

        Collection<Recipe<?>> allRecipes = recipeManager.getRecipes();
        // 配方类型只有十几种，按实例缓存分类结果，避免每个配方都做一次注册表反查
        Map<RecipeType<?>, Boolean> cuttableTypes = new IdentityHashMap<>();

        // 派、蛋糕这类方块食物本身没有食物属性，但会被砧板切开；
        // 先收集砧板配方的输入，让它们也参与词条推导。
        Set<ResourceLocation> cuttingInputs = new HashSet<>();
        for (Recipe<?> recipe : allRecipes) {
            if (!cuttableTypes.computeIfAbsent(recipe.getType(), TraitConfig::isCuttingRecipe)) {
                continue;
            }
            try {
                for (Ingredient ingredient : recipe.getIngredients()) {
                    collectIngredientIds(ingredient, cuttingInputs);
                }
            } catch (RuntimeException ignored) {
                // 无法解析的 ingredient 跳过
            }
        }

        List<DynamicRecipe> recipes = new ArrayList<>();
        for (Recipe<?> recipe : allRecipes) {
            // 动态配方没有固定产物，跳过
            if (recipe.isSpecial()) {
                continue;
            }
            try {
                ItemStack output = recipe.getResultItem(null);
                if (output.isEmpty()) {
                    continue;
                }
                ResourceLocation outputId = BuiltInRegistries.ITEM.getKey(output.getItem());
                if (!isFood(output)
                        && !cuttingInputs.contains(outputId)
                        && !ServingItems.isServingBlock(output.getItem())) {
                    continue;
                }
                // 配料只取一次：推导要跑多轮，重复调用会放大开销
                recipes.add(new DynamicRecipe(recipe, outputId, recipe.getIngredients()));
            } catch (RuntimeException ignored) {
                // 部分配方实现依赖 registries 或结构特殊，跳过即可
            }
        }

        if (recipes.isEmpty()) {
            dynamicTraits = Map.of();
            return;
        }

        Map<ResourceLocation, List<DishTrait>> computed = new HashMap<>();

        for (int round = 0; round < MAX_NESTED_ROUNDS; round++) {
            boolean changed = false;
            for (DynamicRecipe entry : recipes) {
                ResourceLocation outputId = entry.outputId();
                if (traits.containsKey(outputId) || computed.containsKey(outputId)) {
                    continue;
                }
                try {
                    Map<Attribute, Integer> merged = new LinkedHashMap<>();
                    Map<Attribute, List<TraitLabels.Candidate>> labels = new LinkedHashMap<>();
                    for (Ingredient ingredient : entry.ingredients()) {
                        for (DishTrait trait : ingredientTraits(ingredient, computed)) {
                            merged.merge(trait.attribute(), trait.level(), Integer::sum);
                            if (!trait.label().isEmpty()) {
                                labels.computeIfAbsent(trait.attribute(), key -> new ArrayList<>())
                                        .add(new TraitLabels.Candidate(trait.level(), trait.label()));
                            }
                        }
                    }
                    if (merged.isEmpty()) {
                        continue;
                    }
                    List<DishTrait> result = new ArrayList<>();
                    merged.forEach((attribute, level) -> {
                        if (level != 0) {
                            result.add(new DishTrait(attribute, level, false, false,
                                    TraitLabels.pick(labels.get(attribute), level), 0L));
                        }
                    });
                    if (!result.isEmpty()) {
                        computed.put(outputId, List.copyOf(result));
                        changed = true;
                    }
                } catch (RuntimeException exception) {
                    LOGGER.warn("Skipping recipe while computing food traits: {}", exception.toString());
                }
            }
            if (!changed) {
                break;
            }
        }

        dynamicTraits = Map.copyOf(computed);
        FallbackTraits.invalidate();
    }

    private record DynamicRecipe(Recipe<?> recipe, ResourceLocation outputId, List<Ingredient> ingredients) {
    }

    private static boolean isCuttingRecipe(RecipeType<?> type) {
        return CUTTING_BOARD_TYPE.equals(BuiltInRegistries.RECIPE_TYPE.getKey(type));
    }

    /** 1.20.1 用 Item#getFoodProperties 判断是否为食物。 */
    private static boolean isFood(ItemStack stack) {
        return stack.getItem().getFoodProperties() != null;
    }

    /** 收集一条 ingredient 涉及的所有物品 ID，用于判断哪些方块食物会被砧板切开。 */
    private static void collectIngredientIds(Ingredient ingredient, Set<ResourceLocation> target) {
        for (ItemStack stack : ingredient.getItems()) {
            if (!stack.isEmpty()) {
                target.add(BuiltInRegistries.ITEM.getKey(stack.getItem()));
            }
        }

        for (Ingredient.Value value : valuesOf(ingredient)) {
            if (value instanceof Ingredient.TagValue tagValue) {
                TagKey<Item> tag = ((com.ylva.recipe.mixin.TagValueAccessor) (Object) tagValue).ylva$tag();
                var named = BuiltInRegistries.ITEM.getTag(tag);
                if (named.isPresent()) {
                    for (var holder : named.get()) {
                        target.add(BuiltInRegistries.ITEM.getKey(holder.value()));
                    }
                }
            }
        }
    }

    /**
     * 取一条配方的输入词条。
     *
     * <p>厨锅配方常用 tag（如 {@code c:foods/raw_beef}、{@code c:mushroom}），
     * 优先从展开后的物品里找带词条的，若展开为空则直接按 tag 查注册表兜底。</p>
     */
    private static List<DishTrait> ingredientTraits(Ingredient ingredient,
                                                    Map<ResourceLocation, List<DishTrait>> computed) {
        for (ItemStack stack : ingredient.getItems()) {
            if (stack.isEmpty()) {
                continue;
            }
            List<DishTrait> found = lookupTraits(stack.getItem(), computed);
            if (!found.isEmpty()) {
                return found;
            }
        }

        for (Ingredient.Value value : valuesOf(ingredient)) {
            if (value instanceof Ingredient.TagValue tagValue) {
                TagKey<Item> tag = ((com.ylva.recipe.mixin.TagValueAccessor) (Object) tagValue).ylva$tag();
                var named = BuiltInRegistries.ITEM.getTag(tag);
                if (named.isPresent()) {
                    for (var holder : named.get()) {
                        List<DishTrait> found = lookupTraits(holder.value(), computed);
                        if (!found.isEmpty()) {
                            return found;
                        }
                    }
                }
                // 标签为空（例如 c:crops/rice 没有成功加载）时，按标签路径末尾的物品名兜底
                List<DishTrait> guessed = guessFromTag(tag);
                if (!guessed.isEmpty()) {
                    return guessed;
                }
            }
        }
        return List.of();
    }

    /**
     * 1.20.1 的 Ingredient 没有公开 values 字段，通过 {@code IngredientAccessor} mixin 读取，
     * 这样标签兜底逻辑可以和 1.21 版本保持一致。
     */
    private static Ingredient.Value[] valuesOf(Ingredient ingredient) {
        return ((com.ylva.recipe.mixin.IngredientAccessor) (Object) ingredient).ylva$values();
    }

    /**
     * 标签未成功加载时的兜底：按标签路径末尾的物品名猜同名物品。
     *
     * <p>例如 {@code c:crops/rice} 会尝试 {@code farmersdelight:rice}，
     * {@code c:foods/cooked_beef} 会尝试 {@code minecraft:cooked_beef}。</p>
     */
    private static List<DishTrait> guessFromTag(TagKey<Item> tag) {
        String path = tag.location().getPath();
        int slash = path.lastIndexOf('/');
        String name = slash >= 0 ? path.substring(slash + 1) : path;
        if (name.isEmpty()) {
            return List.of();
        }
        for (String namespace : FALLBACK_NAMESPACES) {
            for (String suffix : FALLBACK_SUFFIXES) {
                List<DishTrait> found = traits.get(new ResourceLocation(namespace, name + suffix));
                if (found != null && !found.isEmpty()) {
                    return found;
                }
            }
        }
        return List.of();
    }

    private static List<DishTrait> lookupTraits(Item item, Map<ResourceLocation, List<DishTrait>> computed) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        List<DishTrait> configured = traits.get(id);
        if (configured != null) {
            return configured;
        }
        List<DishTrait> dynamic = computed.get(id);
        if (dynamic != null) {
            return dynamic;
        }
        // 预设系统（关键词 / 标签 / 数值兜底）生成的词条同样要被上层配方继承
        return FallbackTraits.cached(id);
    }

    private record ParsedTrait(ResourceLocation item, DishTrait trait, boolean override) {
    }

    private static Map<ResourceLocation, List<DishTrait>> freeze(Map<ResourceLocation, List<DishTrait>> source) {
        Map<ResourceLocation, List<DishTrait>> frozen = new HashMap<>(source.size());
        source.forEach((item, list) -> frozen.put(item, List.copyOf(list)));
        return Map.copyOf(frozen);
    }

    private static ParsedTrait parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String[] parts = raw.split("\\|");
        if (parts.length < 3) {
            return null;
        }

        ResourceLocation item = ResourceLocation.tryParse(parts[0].trim());
        ResourceLocation attributeId = ResourceLocation.tryParse(parts[1].trim());
        if (item == null || attributeId == null) {
            return null;
        }
        item = ITEM_ALIASES.getOrDefault(item, item);

        int level;
        try {
            level = Integer.parseInt(parts[2].trim());
        } catch (NumberFormatException exception) {
            return null;
        }
        if (level == 0) {
            return null;
        }

        boolean special = false;
        boolean override = false;
        if (parts.length >= 4) {
            for (String token : parts[3].split(",")) {
                String flag = token.trim();
                if (flag.equalsIgnoreCase("special")) {
                    special = true;
                } else if (flag.equalsIgnoreCase("override")) {
                    override = true;
                }
            }
        }
        Attribute attribute = resolveAttribute(attributeId);
        if (attribute == null) {
            return null;
        }

        return new ParsedTrait(item, new DishTrait(attribute, level, special), override);
    }

    /**
     * 查询物品词条：配置文件优先，并用配方推导结果补齐配置没有覆盖的属性。
     *
     * <p>这样既能给切片这类食物追加一条「最大生命值」覆盖，
     * 又不会丢掉从配方推导出来的其他词条。</p>
     */
    public static List<DishTrait> traitsFor(ResourceLocation item) {
        // 完整定义优先：基础食材与已定义食物不会被配方推导污染
        List<DishTrait> configured = traits.get(item);
        if (configured != null) {
            return configured;
        }

        List<DishTrait> dynamic = dynamicTraits.get(item);
        List<DishTrait> override = overrides.get(item);

        // 配方推导有结果时优先使用；为空则回退到预设系统
        List<DishTrait> base;
        if (dynamic != null && !dynamic.isEmpty()) {
            base = dynamic;
        } else {
            Item itemValue = BuiltInRegistries.ITEM.get(item);
            Item blockItem = itemValue == null ? null : ServingItems.blockFor(itemValue);
            if (blockItem != null) {
                // 盘装菜品继承其方块形态的词条
                List<DishTrait> blockTraits = traitsFor(BuiltInRegistries.ITEM.getKey(blockItem));
                base = blockTraits.isEmpty() ? FallbackTraits.cached(item) : blockTraits;
            } else {
                base = FallbackTraits.cached(item);
            }
        }

        if (override == null) {
            return base;
        }
        if (base.isEmpty()) {
            return override;
        }

        Map<Attribute, DishTrait> merged = new LinkedHashMap<>();
        for (DishTrait trait : base) {
            merged.put(trait.attribute(), trait);
        }
        // 仅覆盖指定属性，其余沿用基础词条
        for (DishTrait trait : override) {
            merged.put(trait.attribute(), trait);
        }
        return List.copyOf(merged.values());
    }

    /** 把运行时词条快照还原为词条对象；快照来自玩家营养值条目。 */
    public static List<DishTrait> fromSnapshot(Map<String, Integer> snapshot) {
        if (snapshot.isEmpty()) {
            return List.of();
        }
        List<DishTrait> traits = new ArrayList<>();
        snapshot.forEach((key, level) -> {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id == null) {
                return;
            }
            Attribute attribute = resolveAttribute(id);
            if (attribute == null || level == 0) {
                return;
            }
            traits.add(new DishTrait(attribute, level, false));
        });
        return List.copyOf(traits);
    }

    /** 解析属性 ID，找不到时回退到 1.21 属性别名表。 */
    private static Attribute resolveAttribute(ResourceLocation id) {
        Attribute attribute = BuiltInRegistries.ATTRIBUTE.get(id);
        if (attribute != null) {
            return attribute;
        }
        ResourceLocation alias = ATTRIBUTE_ALIASES.get(id);
        return alias == null ? null : BuiltInRegistries.ATTRIBUTE.get(alias);
    }

    /** 该物品是否在配置中被完整定义（这类物品不会被素材继承覆盖）。 */
    public static boolean hasFixedTraits(ResourceLocation item) {
        return traits.containsKey(item);
    }

    /**
     * 查询成品的词条：优先使用制作时写入的食材快照，已过期的词条会被忽略。
     *
     * <p>多数成品没有过期词条，此时直接复用 {@link CraftedTraits#read} 返回的不可变列表，
     * 省掉一次无意义的拷贝——这个方法在 tooltip 与营养值计算里会被反复调用。</p>
     */
    public static List<DishTrait> traitsFor(ItemStack stack) {
        List<DishTrait> crafted = CraftedTraits.read(stack);
        if (crafted != null) {
            long now = System.currentTimeMillis();
            boolean anyExpired = false;
            for (DishTrait trait : crafted) {
                if (trait.expired(now)) {
                    anyExpired = true;
                    break;
                }
            }
            if (!anyExpired) {
                return crafted;
            }
            List<DishTrait> valid = new ArrayList<>(crafted.size());
            for (DishTrait trait : crafted) {
                if (!trait.expired(now)) {
                    valid.add(trait);
                }
            }
            if (!valid.isEmpty()) {
                return List.copyOf(valid);
            }
        }
        return traitsFor(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static Set<Attribute> trackedAttributes() {
        return trackedAttributes;
    }

    public static double multiComponentBeta() {
        return multiComponentBeta;
    }

    public static int modSmoothCenter() {
        return modSmoothCenter;
    }

    public static double modSmoothWidth() {
        return modSmoothWidth;
    }

    public static Curve lowMod() {
        return lowMod;
    }

    public static Curve highMod() {
        return highMod;
    }
}
