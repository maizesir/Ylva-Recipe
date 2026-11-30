package com.ylva.recipe.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * 方块类分盘食物的识别。
 *
 * <p>按三类结构自动建立「盘装物品 → 方块物品」映射：</p>
 * <ol>
 *   <li>FeastBlock 系：字段 {@code servingItem}（农夫乐事及其衍生模组）</li>
 *   <li>PieBlock 系：字段 {@code pieSlice}（派类方块）</li>
 *   <li>自定义蛋糕：字段 {@code slice}（如暮色风味的 TwilightCakeBlock）</li>
 *   <li>自行实现取餐逻辑的方块：方块名去掉 {@code _block} 后缀即为基名，
 *       同命名空间下名称等于基名或以 {@code 基名_} 开头的物品视为盘装形态</li>
 * </ol>
 *
 * <p>字段查找同时兼容 public 继承字段与 protected / private 声明字段：
 * 例如暮光乐事的 {@code servingItem} 声明在 {@code TSDStageFeastBlock}，
 * 子类自身并没有该字段。</p>
 *
 * <p>扫描只在配方重载时执行，但涉及全部方块与物品：反射按方块类缓存字段，
 * 名称关系按物品下划线前缀反查方块，避免「每个方块遍历全部物品」的平方级开销。</p>
 */
public final class ServingItems {
    private static final String BLOCK_SUFFIX = "_block";
    /** 分盘物品字段的候选名，按优先级排列。 */
    private static final List<String> SERVING_FIELD_NAMES = List.of("servingItem", "pieSlice", "slice");

    /**
     * 命名不符合「方块基名前缀」规律的显式映射。
     *
     * <p>键是盘装物品，值是方块物品。命名关系推导不到时由此兜底。</p>
     */
    private static final Map<ResourceLocation, ResourceLocation> MANUAL_SERVING = Map.ofEntries(
            // 饮酒作乐：方块 fiery_fondue_pot，分装 fiery_fondue（去掉了 _pot）
            Map.entry(ResourceLocation.fromNamespaceAndPath("brewinandchewin", "fiery_fondue"),
                    ResourceLocation.fromNamespaceAndPath("brewinandchewin", "fiery_fondue_pot")),
            // 魔法食事：方块 saingezi_chicken，分装 bowl_of_saingezi_chicken（加了前缀）
            Map.entry(ResourceLocation.fromNamespaceAndPath("farmers_spell", "bowl_of_saingezi_chicken"),
                    ResourceLocation.fromNamespaceAndPath("farmers_spell", "saingezi_chicken")),
            // 魔法食事：方块 icebreaker_bread，分装 icebergcream_sandwich（名称完全不同）
            Map.entry(ResourceLocation.fromNamespaceAndPath("farmers_spell", "icebergcream_sandwich"),
                    ResourceLocation.fromNamespaceAndPath("farmers_spell", "icebreaker_bread")),
            // 我的下界乐事：填馅疣猪兽的盘装部位（plate_of_ 前缀）与烤耳
            Map.entry(ResourceLocation.fromNamespaceAndPath("mynethersdelight", "plate_of_stuffed_hoglin"),
                    ResourceLocation.fromNamespaceAndPath("mynethersdelight", "stuffed_hoglin")),
            Map.entry(ResourceLocation.fromNamespaceAndPath("mynethersdelight", "plate_of_stuffed_hoglin_snout"),
                    ResourceLocation.fromNamespaceAndPath("mynethersdelight", "stuffed_hoglin")),
            Map.entry(ResourceLocation.fromNamespaceAndPath("mynethersdelight", "plate_of_stuffed_hoglin_ham"),
                    ResourceLocation.fromNamespaceAndPath("mynethersdelight", "stuffed_hoglin")),
            Map.entry(ResourceLocation.fromNamespaceAndPath("mynethersdelight", "roast_ear"),
                    ResourceLocation.fromNamespaceAndPath("mynethersdelight", "stuffed_hoglin")),
            // Alex 生物乐事：蒸全鳄是三格结构、17 段分餐，四种盘装部位都算同一个方块
            Map.entry(ResourceLocation.fromNamespaceAndPath("alexsmobsdelight", "bowl_of_stuffed_crocodile"),
                    ResourceLocation.fromNamespaceAndPath("alexsmobsdelight", "steamed_stuffed_crocodile")),
            Map.entry(ResourceLocation.fromNamespaceAndPath("alexsmobsdelight", "bowl_of_stuffed_crocodile_head"),
                    ResourceLocation.fromNamespaceAndPath("alexsmobsdelight", "steamed_stuffed_crocodile")),
            Map.entry(ResourceLocation.fromNamespaceAndPath("alexsmobsdelight", "bowl_of_stuffed_crocodile_tail"),
                    ResourceLocation.fromNamespaceAndPath("alexsmobsdelight", "steamed_stuffed_crocodile")),
            Map.entry(ResourceLocation.fromNamespaceAndPath("alexsmobsdelight", "bowl_of_stuffed_crocodile_leg"),
                    ResourceLocation.fromNamespaceAndPath("alexsmobsdelight", "steamed_stuffed_crocodile"))
    );

    private static final Map<Item, Item> SERVING_TO_BLOCK = new ConcurrentHashMap<>();
    /** {@link #SERVING_TO_BLOCK} 的值集合，避免 {@code containsValue} 线性扫描。 */
    private static final Set<Item> BLOCK_ITEMS = ConcurrentHashMap.newKeySet();
    /** 方块类 → 分盘字段列表；没有字段的类缓存为空列表，省掉重复的反射异常。 */
    private static final Map<Class<?>, List<Field>> SERVING_FIELDS = new ConcurrentHashMap<>();

    private ServingItems() {
    }

    /** 每次配方重建时刷新一次映射。 */
    public static void rebuild() {
        SERVING_TO_BLOCK.clear();
        BLOCK_ITEMS.clear();
        applyManualMappings();
        scanServingField();
        scanNameRelation();
    }

    /** 先套用显式映射，让后续扫描不会覆盖这些已知配对。 */
    private static void applyManualMappings() {
        MANUAL_SERVING.forEach((servingId, blockId) -> {
            Item serving = BuiltInRegistries.ITEM.get(servingId);
            Item block = BuiltInRegistries.ITEM.get(blockId);
            if (serving == null || serving == Items.AIR || block == null || block == Items.AIR) {
                return;
            }
            SERVING_TO_BLOCK.put(serving, block);
            BLOCK_ITEMS.add(block);
        });
    }

    /** FeastBlock / PieBlock 系：读取分盘字段。 */
    private static void scanServingField() {
        for (Block block : BuiltInRegistries.BLOCK) {
            for (Field field : servingFields(block.getClass())) {
                try {
                    Object raw = field.get(block);
                    if (!(raw instanceof Supplier<?> supplier)) {
                        continue;
                    }
                    Object value = supplier.get();
                    if (!(value instanceof Item serving)) {
                        continue;
                    }
                    Item blockItem = block.asItem();
                    if (blockItem != Items.AIR) {
                        SERVING_TO_BLOCK.put(serving, blockItem);
                        BLOCK_ITEMS.add(blockItem);
                    }
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // 单个字段读取失败不影响其余方块
                }
            }
        }
    }

    /** 缓存方块类的分盘字段，兼容 public 继承字段与 protected / private 声明字段。 */
    private static List<Field> servingFields(Class<?> type) {
        return SERVING_FIELDS.computeIfAbsent(type, clazz -> {
            List<Field> fields = new ArrayList<>(SERVING_FIELD_NAMES.size());
            for (String name : SERVING_FIELD_NAMES) {
                Field field = findField(clazz, name);
                if (field != null) {
                    fields.add(field);
                }
            }
            return List.copyOf(fields);
        });
    }

    private static Field findField(Class<?> type, String name) {
        // public 字段（含继承）优先
        try {
            return type.getField(name);
        } catch (NoSuchFieldException ignored) {
            // 回退到声明的非 public 字段
        }
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                try {
                    field.setAccessible(true);
                } catch (RuntimeException ignored) {
                    // 访问被拒时仍返回该字段：读取失败会由调用处按方块跳过，不影响整轮扫描
                }
                return field;
            } catch (NoSuchFieldException ignored) {
                // 继续向父类查找
            }
        }
        return null;
    }

    /**
     * 自行实现取餐的方块：方块名去掉 {@code _block} 得到基名，
     * 同命名空间下名称等于基名或以 {@code 基名_} 开头的物品视为盘装形态。
     *
     * <p>反向按物品查方块：一个物品的候选基名就是它自身路径的下划线前缀，
     * 每个基名只要两次哈希查找（{@code 基名} 与 {@code 基名_block}）。
     * 与逐方块遍历物品的实现等价，但复杂度从「方块 × 物品」降到「物品 × 前缀数」。</p>
     */
    private static void scanNameRelation() {
        Map<String, Map<String, BlockRef>> blocksByNamespace = new HashMap<>();
        int order = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            Item blockItem = block.asItem();
            if (blockItem == Items.AIR) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(blockItem);
            blocksByNamespace
                    .computeIfAbsent(id.getNamespace(), key -> new HashMap<>())
                    .putIfAbsent(id.getPath(), new BlockRef(blockItem, order++));
        }

        for (Item item : BuiltInRegistries.ITEM) {
            if (SERVING_TO_BLOCK.containsKey(item)) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            Map<String, BlockRef> candidates = blocksByNamespace.get(id.getNamespace());
            if (candidates == null) {
                continue;
            }

            BlockRef best = null;
            String base = id.getPath();
            while (true) {
                best = pickCloser(best, candidates.get(base), item);
                best = pickCloser(best, candidates.get(base + BLOCK_SUFFIX), item);

                int underscore = base.lastIndexOf('_');
                if (underscore <= 0) {
                    break;
                }
                base = base.substring(0, underscore);
            }

            if (best != null) {
                SERVING_TO_BLOCK.put(item, best.item());
                BLOCK_ITEMS.add(best.item());
            }
        }
    }

    /**
     * 取注册顺序更靠后的候选。
     *
     * <p>与「逐方块遍历物品、后写的覆盖先写的」保持一致，避免同一个物品命中多个基名时
     * 两种实现给出不同结果。</p>
     */
    private static BlockRef pickCloser(BlockRef current, BlockRef candidate, Item item) {
        if (candidate == null || candidate.item() == item) {
            return current;
        }
        if (current == null || candidate.order() > current.order()) {
            return candidate;
        }
        return current;
    }

    private record BlockRef(Item item, int order) {
    }

    /** 盘装物品对应的方块物品；不是盘装则返回 null。 */
    public static Item blockFor(Item serving) {
        return SERVING_TO_BLOCK.get(serving);
    }

    /** 该物品是否是某个分盘方块的方块形态。 */
    public static boolean isServingBlock(Item item) {
        return BLOCK_ITEMS.contains(item);
    }
}
