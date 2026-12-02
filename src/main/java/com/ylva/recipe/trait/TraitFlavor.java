package com.ylva.recipe.trait;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 基础词条的形态描述表。
 *
 * <p>每个属性对应七个档位的描述：负等级、Lv1~2、Lv3、Lv4、Lv5、Lv6、Lv7+。</p>
 */
public enum TraitFlavor {
    ATTACK_DAMAGE("minecraft:generic.attack_damage", "脂肪含量",
            "干巴巴", "稍湿润", "湿润", "富含脂肪", "多汁", "脂肪满溢"),
    MAX_HEALTH("minecraft:generic.max_health", "尺寸",
            "蝙蝠尺寸", "青蛙尺寸", "南瓜尺寸", "怪物尺寸", "监守者尺寸", "巨人尺寸"),
    MOVEMENT_SPEED("minecraft:generic.movement_speed", "新鲜度",
            "已经死了", "勉强能动", "还能活动", "活力尚佳", "活力四射", "生气勃勃"),
    ATTACK_SPEED("minecraft:generic.attack_speed", "味道",
            "臭", "微香", "好味道", "香气扑鼻", "香飘十里", "香满天"),
    ARMOR_TOUGHNESS("minecraft:generic.armor_toughness", "稀有度",
            "无聊", "比较罕见", "罕见", "稀有", "特别稀有", "极稀有"),
    ARMOR("minecraft:generic.armor", "弹性",
            "没有弹性", "稍有弹性", "粘弹", "软弹", "可拉伸", "无限拉伸"),
    BLOCK_BREAK_SPEED("minecraft:player.block_break_speed", "甜度",
            "苦", "有点甜", "甜", "很甜", "超甜", "糖分炸弹"),
    ENTITY_INTERACTION_RANGE("minecraft:player.entity_interaction_range", "外观",
            "不起眼", "有点在意", "很在意", "美观", "有美感", "好看死了"),
    SNEAKING_SPEED("minecraft:player.sneaking_speed", "口味",
            "清淡", "味道独特", "奶油味", "醇厚", "浓郁", "丝般口感"),
    ATTACK_KNOCKBACK("minecraft:generic.attack_knockback", "浓度",
            "低浓度", "稍浓", "浓", "非常浓", "特浓", "浓缩", "超特浓缩"),
    STEP_HEIGHT("minecraft:generic.step_height", "细腻度",
            "很粗糙", "粗糙", "细致", "细腻", "非常细腻", "极细腻"),
    BLOCK_INTERACTION_RANGE("minecraft:player.block_interaction_range", "色彩",
            "暗色", "淡色", "彩色", "鲜艳", "很鲜艳", "万色"),
    SUBMERGED_MINING_SPEED("minecraft:player.submerged_mining_speed", "维生素",
            "有害物质", "微量维生素", "少量维生素", "中量维生素", "大量维生素", "丰富维生素", "维生素的宝库"),
    KNOCKBACK_RESISTANCE("minecraft:generic.knockback_resistance", "口感",
            "松软", "酥脆", "微脆", "爽脆", "嘎嘣脆", "硬又脆"),
    SAFE_FALL_DISTANCE("minecraft:generic.safe_fall_distance", "刺激程度",
            "不刺激", "稍微刺激", "刺激", "很刺激", "特别刺激", "刺激到恐怖"),
    LUCK("minecraft:generic.luck", "光泽度",
            "磨砂", "光泽一般", "光滑", "光亮", "靓丽光泽", "迷人的光泽"),

    // ===== 铁魔法联动：属性未安装时不会被注册表命中，词条自然失效 =====
    MAX_MANA("irons_spellbooks:max_mana", "神经",
            "神经萎缩", "提神醒脑", "神经活跃", "益生元", "优异递质", "突触生长"),
    MANA_REGEN("irons_spellbooks:mana_regen", "智力",
            "脑袋尖尖", "补脑", "有益大脑", "思维敏捷", "智慧过人", "脑白金"),
    SPELL_POWER("irons_spellbooks:spell_power", "口腔",
            "容易蛀牙", "富含纤维", "锻炼牙周", "美白牙齿", "清新口气", "令人亲近", "唇齿留芳"),
    HOLY_SPELL_POWER("irons_spellbooks:holy_spell_power", "纯净度",
            "浑浊", "微清", "清澈", "透亮", "纯净", "纯洁", "祝圣美餐"),
    BLOOD_SPELL_POWER("irons_spellbooks:blood_spell_power", "铁含量",
            "贫血", "微铁", "补铁", "高铁", "富铁", "堪比菠菜", "水手的珍藏"),
    EVOCATION_SPELL_POWER("irons_spellbooks:evocation_spell_power", "仪式感",
            "毫无气氛", "有点讲究", "精致", "摆盘特色", "烛光晚餐", "祭神供品", "英雄宴"),
    ELDRITCH_SPELL_POWER("irons_spellbooks:eldritch_spell_power", "陈化度",
            "未经时间", "微陈", "陈化", "陈年", "古早", "传承名菜", "千年腊香"),
    FIRE_SPELL_POWER("irons_spellbooks:fire_spell_power", "辣度",
            "寡淡", "微辣", "中辣", "重辣", "变态辣", "鲜辣可口", "要喷火了"),
    LIGHTNING_SPELL_POWER("irons_spellbooks:lightning_spell_power", "气泡感",
            "无气", "微泡", "起泡", "碳酸", "夏日必备", "解暑嗝", "舌尖通电"),
    ICE_SPELL_POWER("irons_spellbooks:ice_spell_power", "解腻",
            "油腻", "不串味", "解腻", "清爽", "爽口", "薄荷感", "透心凉"),
    NATURE_SPELL_POWER("irons_spellbooks:nature_spell_power", "有机",
            "化学残留", "绿色食品", "有机", "天然", "野生", "原始", "大自然本身"),
    ENDER_SPELL_POWER("irons_spellbooks:ender_spell_power", "产地",
            "来路不明", "本土", "进口货", "外来风味", "神秘香料", "珍品特产", "异界佳肴"),
    COOLDOWN_REDUCTION("irons_spellbooks:cooldown_reduction", "消化速度",
            "会闹肚子", "还想吃", "缓释", "肠胃友好", "易消化", "快速吸收", "食疗之道"),
    SPELL_RESIST("irons_spellbooks:spell_resist", "嚼劲",
            "没劲", "藕断丝连", "稍有嚼劲", "筋道", "Q弹", "牙口挑战", "百吃不厌");

    private final ResourceLocation attributeId;
    private final String flavorName;
    private final String[] tiers;

    /** 属性注册名 → 形态描述，避免每次取材时线性遍历枚举。 */
    private static final Map<ResourceLocation, TraitFlavor> BY_ATTRIBUTE_ID = buildIndex();

    TraitFlavor(String attributeId, String flavorName, String... tiers) {
        this.attributeId = ResourceLocation.parse(attributeId);
        this.flavorName = flavorName;
        this.tiers = tiers;
    }

    private static Map<ResourceLocation, TraitFlavor> buildIndex() {
        Map<ResourceLocation, TraitFlavor> index = new HashMap<>();
        for (TraitFlavor flavor : values()) {
            index.put(flavor.attributeId, flavor);
        }
        return Map.copyOf(index);
    }

    public ResourceLocation attributeId() {
        return attributeId;
    }

    public String flavorName() {
        return flavorName;
    }

    /** 按等级取形态描述；等级可以是任意整数。 */
    public String flavorFor(int level) {
        return tiers[Math.min(tierIndex(level), tiers.length - 1)];
    }

    /** 把等级映射到描述档位索引：0 负等级、1 为 Lv1~2、2~5 依次对应 Lv3~6、6 为 Lv7+。 */
    private static int tierIndex(int level) {
        if (level <= 0) {
            return 0;
        }
        if (level <= 2) {
            return 1;
        }
        if (level >= 6) {
            return level == 6 ? 5 : 6;
        }
        return level - 1;
    }

    public static String flavorFor(Holder<Attribute> attribute, int level) {
        ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(attribute.value());
        if (id == null) {
            return null;
        }
        TraitFlavor flavor = BY_ATTRIBUTE_ID.get(id);
        return flavor == null ? null : flavor.flavorFor(level);
    }

    /**
     * 形态描述的语言键，形如 {@code ylva_recipe.trait.flavor.max_health.6}。
     *
     * <p>渲染端用 {@code Component.translatable} 取值，语言文件缺失时回退到键本身。</p>
     */
    public static String keyFor(Holder<Attribute> attribute, int level) {
        ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(attribute.value());
        if (id == null) {
            return null;
        }
        TraitFlavor flavor = BY_ATTRIBUTE_ID.get(id);
        if (flavor == null) {
            return null;
        }
        int index = Math.min(tierIndex(level), flavor.tiers.length - 1);
        // 属性路径里有下划线版本号（generic.max_health），语言键中统一替换掉点号
        return "ylva_recipe.trait.flavor." + id.getPath().replace('.', '_') + "." + index;
    }

    /** 内置词条涉及的全部属性，用于重算时清理旧修饰符。 */
    public static Set<Holder<Attribute>> builtinAttributes() {
        Set<Holder<Attribute>> attributes = new LinkedHashSet<>();
        for (TraitFlavor flavor : values()) {
            Attribute attribute = BuiltInRegistries.ATTRIBUTE.get(flavor.attributeId);
            if (attribute != null) {
                attributes.add(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute));
            }
        }
        return attributes;
    }
}
