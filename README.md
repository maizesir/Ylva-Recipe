# Ylva Recipe / 伊尔瓦食谱

> A nutrition and food-trait system for Minecraft 1.21.1 (NeoForge).
> 为 Minecraft 1.21.1（NeoForge）打造的营养值与食物词条系统。

[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green.svg)](https://minecraft.net)
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.x-orange.svg)](https://neoforged.net)
[![Java](https://img.shields.io/badge/Java-21-red.svg)](https://adoptium.net)

---

## 简介

伊尔瓦食谱为 Minecraft 带来一套营养值与食物词条系统。你吃下的每一餐都不只是回复饥饿值——它会成为持续存在的能力加成，影响你的属性；你用的每一种食材，也会在最终的菜肴上留下痕迹。

用龙肉烹饪，你的炖菜就会带上【龙】词条；堆够扎实的食材，你的生命上限就会增长；营养值流逝后，这些加成也会悄然消退。食物的效果，会在被吃掉后才正式开始。

**English**: Every meal becomes a lasting buff instead of a disposable consumable. Dishes inherit traits from their ingredients, nutrition decides how strong those traits are, and keywords on ingredient IDs unlock signature bonuses.

## 特性

| 系统 | 说明 |
|---|---|
| 营养值 | 进食累积、随时间流逝，高低影响被动回血与词条强度 |
| 食物词条 | 菜肴从食材继承词条，二十余种属性，每种七档描述 |
| 强度分档 | 稀薄削弱、浓郁强化、溢出时压缩词条数量换取质量 |
| 关键词 | 注册名命中关键词的食材携带专属词条，三十余个条目 |
| 收纳 | 末影保温桶（27 格）、粗布饭盒（9 格） |
| 联动 | 铁魔法 14 个法术属性词条 |

## 环境要求

- **Minecraft** 1.21.1
- **NeoForge** 21.1.x
- **Java** 21

## 构建

```bash
# Linux / macOS
./gradlew build

# Windows
gradlew.bat build
```

产物位于 `build/libs/ylva-recipe-0.1.0.jar`。

## 开发环境

```bash
# 启动客户端
./gradlew runClient

# 启动服务端
./gradlew runServer

# 数据生成（如已配置）
./gradlew runData
```

## 兼容性

通过标准 `Recipe` 接口读取配方，模组厨具无需专门适配即可接入。已验证：

- 农夫乐事、末地乐事、我的下界乐事、新生乐事
- 魔法食事、地牢乐事、暮光乐事、暮色风味乐事
- 云端之乐、矿工乐事、饮酒作乐、幻梦欢宴
- Alex 生物乐事、铁魔法

方块类食物支持 `FeastBlock` / `PieBlock` / 自定义字段三种分盘结构，独特厨具通过遍历全部配方类型自动纳入。

## 配置

配置文件位于 `config/ylva_recipe-common.toml`：

- `foodTraits` — 食物词条表，格式 `item|attribute|level[|flags]`，`flags` 支持 `override`（叠加）与 `special`
- `nutritionDecay` — 营养值流逝速度
- 分档阈值与各档倍率

修改后需重启或 `/reload` 生效。

## 项目结构

```
src/main/java/com/ylva/recipe/
├── attachment/   营养值数据附件
├── attribute/    自定义属性注册
├── client/       Tooltip 与视野效果
├── compat/       厨锅追踪、分盘物品识别
├── config/       配置定义
├── event/        事件监听
├── item/         收纳道具
├── menu/         容器 GUI
├── mixin/        与农夫乐事等模组的注入
├── nutrition/    营养值计算与存储
└── trait/        词条系统核心
```

## 许可证

本项目采用 **GNU General Public License v3.0**，详见 [LICENSE](LICENSE)。

## 致谢

灵感来源于日本作者 **Noa** 的独立游戏《**Elin**》，并受到 **The Spice of Life** 与 **Diet** 两款模组的启发。

部分开发工作使用了 AI 辅助，所有产出均经过开发者审核与实测。
