# Ylva Recipe

**Ylva Recipe** brings a nutrition and food-trait system to Minecraft. Every meal you eat is more than hunger points — it becomes a lasting buff that influences your attributes, and every ingredient you cook with leaves its mark on the final dish.

Cook with dragon meat and your stew carries the **Dragon** trait. Stack enough hearty ingredients and your health pool grows. Let your nutrition fade and the bonus quietly slips away. A meal's effect only truly begins after it has been eaten.

## Features

**Nutrition System**
- Every food you eat contributes nutrition points that accumulate over time
- Nutrition slowly decays, so a varied diet matters more than a single feast
- High nutrition grants passive regeneration; the strength scales with how well-fed you are

**Food Trait System**
- Dishes inherit traits from their ingredients — the final stats are the sum of what went into the pot
- Twenty-plus attributes are supported, covering health, attack damage, movement speed, armor, mining speed, luck, and more
- Seven descriptive tiers per attribute, so a max-health trait reads as *Bat-Sized → Frog-Sized → Pumpkin-Sized → … → Giant-Sized* instead of a bare number
- Traits are derived from recipes automatically, including modded cooking pots, ovens, cutting boards, and ritual altars

**Tiered Strength**
- Low nutrition weakens your traits; high nutrition strengthens them
- When nutrition overflows, a dish must specialize — its traits condense, trading breadth for strategic depth

**Keyword Traits**
- Ingredients tied to certain keywords carry signature traits
- Over thirty keywords are supported, from **Dragon**, **Warden**, and **Nether Star** to crossover entries like **Chimera**, **Ascension**, and **Goodberry**
- When several keywords share an attribute, the displayed name follows whichever tier best matches the final value

**Storage**
- **Ender Thermos** — 27 slots, a better vessel for your table
- **Cloth Lunchbox** — 9 slots, compact and portable

**Configuration**
- Nutrition decay rate, tier thresholds, trait values, and keyword entries are all configurable
- Default trait tables cover vanilla food, Farmer's Delight ingredients, and a growing list of modded dishes

## Compatibility

Ylva Recipe reads recipes through the standard `Recipe` interface, so modded cooking equipment works without dedicated patches. Tested integrations include:

- Farmer's Delight — cooking pot, cutting board, and feast blocks
- Ends Delight — braised dragon leg and other multi-part feasts
- My Nether's Delight — stuffed hoglin, ghasta with cream, and feast servings
- Ars Nouveau Flavors Delight — Chimera stew and Salad Feast
- Farmers Spell n Spellbook — magic cooking pot, cakes, pies, and tarts
- Dungeons Delight — monster pot, ossobuco, and pizzas
- Twilight Delight / Twilight Spark's Delight — feasts and abyss pies
- Delight o Flight — cakes, hotpots, and puddings
- Miner's Delight — copper pot soups and feast blocks
- Brewin' And Chewin' — sliced cakes and fondue
- Eidolon Edoni — pies and feasts
- Alex's Delights — steamed stuffed crocodile and its serving cuts
- Iron's Spells 'n Spellbooks — fourteen spell-related attributes with themed flavor text, plus extra default traits for Farmers Spell dishes

## Inspiration & Credits

Ylva Recipe is inspired by **Elin**, the independent RPG by Japanese developer **Noa**, whose food system treats every meal as a permanent part of your character's growth rather than a disposable consumable.

It also draws from two Minecraft mods: **The Spice of Life**, which rewards dietary variety over repeating the same food, and **Diet**, which tracks nutrition across food groups.

## AI-Assisted Development

Parts of this mod were developed with AI assistance — compatibility research across mod source code, trait table generation, documentation, and code review. All AI-generated output was reviewed and tested by the developers before release.

## Q&A

**Q: Is Ylva Recipe a Farmer's Delight addon?**
A: No. Ylva Recipe is a standalone nutrition and food-trait system, but it integrates with a wide range of Farmer's Delight addons, making it directly usable in Farmer's Delight modpacks.

**Q: Will it support other food mods?**
A: Possibly. Mods like **Kaleidoscope Cookery** are on our radar, but our priority is the stability of what we already ship.

---

# 伊尔瓦食谱

**伊尔瓦食谱**为 Minecraft 带来一套营养值与食物词条系统。你吃下的每一餐都不只是回复饥饿值——它会成为持续存在的能力加成，影响你的属性；你用的每一种食材，也会在最终的菜肴上留下痕迹。

用龙肉烹饪，你的炖菜就会带上**【龙】**词条；堆够扎实的食材，你的生命上限就会增长；营养值流逝后，这些加成也会悄然消退。食物的效果，会在被吃掉后才正式开始。

## 特色

**营养值系统**
- 每份食物都会累积营养值，随时间缓慢流逝
- 营养值越高，被动回血越强；饮食多样化比单次暴食更有效

**食物词条系统**
- 菜肴从食材继承词条，最终属性是锅里所有材料的叠加
- 支持二十余种属性：生命值、攻击伤害、移动速度、护甲、挖掘速度、幸运等
- 每种属性有七个描述档位，生命值词条会显示为「蝙蝠尺寸 → 青蛙尺寸 → 南瓜尺寸 → … → 巨人尺寸」，而不是干巴巴的数字
- 词条由配方自动推导，模组厨具、烤炉、砧板、仪式祭坛均可纳入

**强度分档**
- 营养值偏低时词条被削弱，营养充足时词条则会被强化
- 当营养溢出时，食物的词条则需专精化，更具策略性

**关键词词条**
- 特定关键词的食材会携带专属词条
- 支持三十余个关键词：龙、监守者、下界之星、奇美拉、晋升、神莓

**收纳道具**
- **末影保温桶**——27 格，能为你提供更好的餐具
- **粗布饭盒**——9 格，轻便随身

**配置**
- 营养流逝速度、分档阈值、词条数值、关键词条目均可配置
- 默认词条表覆盖原版食物、农夫乐事基础食材，以及不断扩充的模组菜品

## 兼容性

本模组通过标准 `Recipe` 接口读取配方，模组厨具无需专门适配即可接入。已验证的联动包括：

- 农夫乐事——厨锅、砧板、盛宴方块
- 末地乐事——浇汁龙腿等多段式盛宴
- 我的下界乐事——填馅疣猪兽、岩浆膏恶魂意面、盛宴分盘
- 新生乐事——奇美拉炖肉、沙拉盛宴
- 魔法食事——魔法厨锅、蛋糕、派与挞
- 地牢乐事——怪物锅、炖骨、披萨
- 暮光乐事 / 暮色风味乐事——盛宴与深渊派
- 云端之乐——蛋糕、火锅、布丁
- 矿工乐事——铜锅汤品与盛宴方块
- 饮酒作乐——切片蛋糕与奶酪火锅
- 幻梦欢宴——派与盛宴
- Alex 生物乐事——蒸全鳄及其分餐部位
- 铁魔法——十四个法术属性词条及主题描述，并为魔法食事食物提供额外默认词条

## 灵感与致谢

本模组的灵感来源于日本作者 **Noa** 制作的独立游戏《**Elin**》——它的食物系统把「每一餐」都当作角色成长的永久组成部分，而非一次性消耗品。

同时，本模组也受到两款 Minecraft 模组的启发：**The Spice of Life（生活调味料）** 鼓励饮食多样化、抑制重复进食，**Diet（均衡饮食）** 则追踪不同营养分组的摄入。

## AI 辅助开发

本模组的部分工作使用了 AI 辅助，包括跨模组源码的兼容性调研、词条表生成、文档撰写与代码审查。所有 AI 产出在发布前均经过开发者审核与实测。

## Q&A

**Q：伊尔瓦食谱是一个农夫乐事附属吗？**
A：并不是。伊尔瓦食谱是一套独立的营养值与食物词条系统，不过它兼容了大量农夫乐事相关附属，可以为农夫乐事环境下的模组包提供直接而可用的内容。

**Q：会兼容其它的食物模组吗？**
A：未来可能会兼容《森罗物语：厨房》（Kaleidoscope Cookery）之类的优秀模组，但更重要的是我们模组本身内容的稳定性。
