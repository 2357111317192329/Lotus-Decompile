# 官方更新日志 vs 代码实证

用作者公布的 19.6 更新日志，逐条到反编译结果里找对应证据。**日志里的每一条都能在代码里定位到。**

> 重要更正：版本对比的基线必须用 **`1.21.11-18.2`（110 个类，真正的 18.2）**。
> `1.21.11-18.2-fork-1`（135 个类）按参考仓库 README 的说法是「18.2 + 移植过来的 19.6 功能」，
> 它**已经有 19.6 的模块改名和新功能类**——用它做命名参考是对的，用它算版本差异会严重低估改动量。

## 一、功能改名：所有功能都增加了前缀字母 ✅

两个分支逐个比对模块注册字符串（`super("名字", "描述")`，字符串是权威数据）：

| 模块类 | 18.2 | 19.6 |
|---|---|---|
| AutoClearUp | 自动分类 | **S**自动分类 |
| AutoCrafting | 自动合成 | **S**自动合成 |
| AutoEnchantment | 自动附魔 | **A**自动附魔 |
| AutoHelmet | 自动头盔 | **L**自动头盔 |
| AutoKit | 自动Kit | **S**自动Kit |
| AutoPlaceMap | 自动贴画 | **M**自动贴画 |
| AutoPrinterMap | 制图师 | **M**制图师 |
| AutoSignPlus | 自动签名 | **L**自动签名 |
| EntityList | 实体列表 | **V**实体列表 |
| GatherOrder | 集结令 | **L**集结令 |
| I18nModule | 国际化 | **L**国际化 |
| ItemClearUp | 快捷物品操作 | **L**快捷物品操作 |
| MosquitoCoilScan | 螺旋扫图 | **H**螺旋扫图 |
| PreviewTool | 预览器 | **V**预览器 |
| RaidHelper | 袭击助手 | **A**袭击助手 |
| RedstoneAssist | 生电辅助 | **V**生电辅助 |
| StorageEspPlus | 存储查找增强 | **V**存储查找增强 |
| VillagerBookRoller | 刷附魔书 | **A**刷附魔书 |
| VillagerTrader | 自动村民交易 | **A**自动村民交易 |

**19 个模块加了前缀**（S/A/L/M/V/H），与日志完全一致。

## 二、逐条核对

| 日志条目 | 代码实证 | 结论 |
|---|---|---|
| **地图画复制**：新功能 | 新模块 `M地图画复制`（`AutoMapCopy`），18.2 中不存在，+18 个方法 | ✅ |
| **刷怪笼检测**：新功能，移植自 TrouserStreak | 新模块 `H刷怪笼激活检测`（`ActivatedSpawnerDetector`），35 个设置项，含 `$SwitchMap$…$SpawnerType` 合成类 | ✅ |
| **Lotus助手**：统一配置服务器标识方式、物品栏锁定 | 类在 18.2 已存在但**无任何设置项**；19.6 新增 `服务器标识方式`、`锁定物品栏` | ✅ 属重做而非新建类 |
| **自动分类**：重写，不依赖活塞改手动挖，支持外部配置文件 | 新增 `散装物品配置`（外部配置文件路径）、`拿取空盒数`；删除 `提取整盒物品`；方法 +3/−9 | ✅ |
| **自动Kit**：重写，改用自动分类的配置 | 新增 `拿取空盒数`；API 从 `putKit/takeEmptyKit/placeEmptyKit/scanPositions` 改为 `putFinishKit/putMiscKit/dispatch/initWarehouse` | ✅ |
| **制图师**：增加自动命名，优化排序算法 | 新增设置 `自动命名`、删除 `打印范围`；18.2 的 `SortAlgorithm` 枚举被删除，改为 `PrinterSorter`（枚举常量带方法体，远处/近处） | ✅ |
| **自动贴画**：支持从收纳袋拿取，可移动放置 | `BundleContentsComponent`、`BundleItem`、`findBundleSlotWithAny`；模块描述本身已写明「支持从收纳袋取画, 超出手长范围的位置会等靠近后再贴」 | ✅ |
| **快捷物品操作**：排序支持收纳袋，兼容地图画 | 删除设置 `排序排除格子`（排序算法重做） | ✅ |
| **实体列表**：重要物品渲染、连接线、末地实体、玩家盔甲类型、玩家上限 | 设置项 +9/−1：`重点关注物品渲染`、`连接线`、`末地实体`、`合金玩家颜色`、`钻石玩家颜色`、`玩家数量限制`、`渲染模式`、`填充不透明度`、`其他玩家颜色`；删除 `玩家颜色` | ✅✅ 完全对应 |
| **预览器**：盒子预览、收纳袋预览（ctrl 锁定）、缓存持久化 | 新增 `盒子预览`、`固定按键`、`持久化缓存`；删除 `清除距离`；新类 `BoxPreviewRenderer`（含 `EntryGrid`/`PreviewEntry` 两个内部类） | ✅ |
| **集结令**：随机延迟（2 秒内）、随机数字后缀 | `RandomUtils`、`Random`、常量 `RANDOM_PLACEHOLDER = "{random}"`、默认消息 `"{random} Lotus-{version}"` | ✅ |
| **打印机**：反作弊调整，火把和漏斗兼容 | 新类 `Printer`（18.2 的 `LitematicaPrinter` 被删除）；`Properties.HOPPER_FACING` 等方块状态处理 | ✅ |
| **按需加载**：按 mod 加载功能 | `MeteorLotus.onInitialize` 里 `ModsCheck.hasBaritone()`、`hasLitematica()` 分支；新增注册类 `BaritoneModules`、`SchematicModules`、`BaritoneSchematicModules` | ✅ |
| **功能改名**：加前缀字母 | 见上表，19/20 个模块 | ✅ |

## 三、日志里没提、但代码里确实新增的模块

| 模块 | 说明 |
|---|---|
| `S自动备货`（`AutoStockUp`） | 18.2 没有；属于「其他更新」未列出的一项 |
| `A打印机`（`Printer`） | 日志归在「打印机：优化」，实际是**新类**（旧的 `LitematicaPrinter` 已删除） |

## 四、删除的类（18.2 → 19.6）

`LitematicaPrinter`、`PlaceBlockHelper`、`SortAlgorithm`、`BlockPlaceUtils`
—— 都是旧的打印/放置实现，被新的 `Printer` / `PrinterSorter` / `PrinterBlockState` 体系整体取代。
