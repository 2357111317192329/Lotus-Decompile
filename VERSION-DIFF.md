# Lotus 19.6 vs 18.2 — 结构对比

配对分两轮：先按 **(方法名, JVM 签名)** 精确配对；剩下的再按 **签名** 补配，
用来捕获「形状没变但改了名」的方法（或者是我们这边没还原出名字的方法）。
两轮都配不上的，才是真正的新增 / 删除。

方法体用「被调用方法名集合 + 字符串常量集合 + 控制流计数」做指纹比对，
反编译风格差异不计入改动。

## 总览

| 项目 | 数量 |
|---|---:|
| 19.6 顶层类 | 133 |
| 18.2 顶层类 | 110 |
| **新增类** | **27** |
| **删除类** | **4** |
| 共有类 | 106 |

| 方法 未变（同名同签名，指纹一致） | 558 |
| 方法 逻辑改动（同名同签名，且参考里没有相同方法体） | 183 |
| 方法 疑似命名错配（我方方法体=参考里另一个方法） | 12 |
| 方法 签名变更（同名不同参数） | 11 |
| 方法 仅改名（签名相同、名字不同） | 22 |
| 方法 新增 | 147 |
| 方法 删除 | 76 |

| 字段 新增（按类型） | 122 |
| 字段 删除（按类型） | 26 |

| 设置项 新增 | 18 |
| 设置项 删除 | 6 |

## 新增类

* `BaritoneModules`
* `BaritoneSchematicModules`
* `SchematicModules`
* `BlockPosBo`
* `OffsetRegion`
* `SpawnerType`
* `ContainerTooltipTextEvent`
* `DrawMouseoverTooltipEvent`
* `IsPointOverSlotEvent`
* `ContainerComponentMixin`
* `ActivatedSpawnerDetector`
* `AutoMapCopy`
* `AutoStockUp`
* `BoxPreviewRenderer`
* `ContainerHighlightRenderer`
* `ContainerMarkRenderer`
* `ContainerMarkStateManager`
* `KitIconRenderer`
* `KitSpreadRenderer`
* `Printer`
* `WarehouseModule`
* `PrinterBlockState`
* `PrinterSorter`
* `ConfigUtils`
* `GsonUtils`
* `NumberNameComparator`
* `WarehouseHelper`

## 删除类

* `LitematicaPrinter`
* `PlaceBlockHelper`
* `SortAlgorithm`
* `BlockPlaceUtils`

## 改动排行

| 类 | 新增方法 | 删除方法 | 逻辑改动 | 签名变更 | 仅改名 | 未变 |
|---|---:|---:|---:|---:|---:|---:|
| `PreviewTool` | 7 | 22 | 9 | 0 | 2 | 0 |
| `HeInvUtils` | 10 | 13 | 5 | 0 | 2 | 10 |
| `HeBlockUtils` | 7 | 2 | 16 | 2 | 3 | 21 |
| `AutoClearUp` | 3 | 9 | 7 | 0 | 10 | 2 |
| `AutoPrinterMap` | 6 | 2 | 15 | 1 | 0 | 18 |
| `ItemClearUp` | 4 | 2 | 13 | 0 | 0 | 14 |
| `AutoKit` | 0 | 7 | 11 | 0 | 0 | 4 |
| `BaseModule` | 6 | 1 | 4 | 1 | 2 | 30 |
| `ShulkerBoxReader` | 1 | 3 | 7 | 0 | 0 | 10 |
| `HandledScreenMixin` | 10 | 0 | 0 | 0 | 0 | 0 |
| `EntityList` | 3 | 1 | 5 | 1 | 0 | 8 |
| `AutoPlaceMap` | 6 | 1 | 3 | 0 | 0 | 10 |
| `VillagerTrader` | 0 | 0 | 9 | 0 | 0 | 13 |
| `AutoEnchantment` | 1 | 0 | 8 | 0 | 0 | 11 |
| `ElytraTakeoffEvent` | 3 | 3 | 0 | 2 | 0 | 3 |
| `CustomTextRendererMixin` | 8 | 0 | 0 | 0 | 0 | 0 |
| `MosquitoCoilScan` | 0 | 2 | 5 | 0 | 0 | 11 |
| `LotusUtils` | 6 | 0 | 0 | 0 | 0 | 7 |
| `HePosUtils` | 5 | 0 | 1 | 0 | 0 | 5 |
| `GatherOrder` | 2 | 0 | 4 | 0 | 0 | 1 |
| `Event` | 2 | 2 | 0 | 2 | 0 | 6 |
| `SpiralNavigator` | 0 | 0 | 5 | 0 | 0 | 12 |
| `PlayerWarp` | 3 | 1 | 0 | 1 | 0 | 4 |
| `HeItemUtils` | 5 | 0 | 0 | 0 | 0 | 3 |
| `EnchantmentUtils` | 0 | 0 | 5 | 0 | 0 | 10 |
| `VillagerBookRoller` | 0 | 0 | 4 | 0 | 0 | 15 |
| `RedstoneAssist` | 0 | 1 | 3 | 0 | 0 | 20 |
| `MosquitoCoilStateManager` | 1 | 0 | 3 | 0 | 0 | 2 |
| `ModsCheck` | 1 | 0 | 1 | 0 | 2 | 0 |
| `MeteorModUtils` | 1 | 0 | 3 | 0 | 0 | 2 |
| `MeteorLotus` | 1 | 1 | 2 | 0 | 0 | 3 |
| `ItemBo` | 2 | 0 | 2 | 0 | 0 | 10 |
| `I18nModule` | 0 | 1 | 3 | 0 | 0 | 1 |
| `I18nManager` | 0 | 0 | 4 | 0 | 0 | 16 |
| `HandledScreenRenderEvent` | 2 | 1 | 0 | 1 | 0 | 5 |
| `AutoCrafting` | 0 | 0 | 4 | 0 | 0 | 7 |
| `StorageItem` | 0 | 0 | 3 | 0 | 0 | 6 |
| `StorageEspPlus` | 0 | 0 | 3 | 0 | 0 | 2 |
| `StepModule` | 0 | 1 | 2 | 0 | 0 | 24 |
| `Pitch40Controller` | 0 | 0 | 3 | 0 | 0 | 6 |
| `MixinStorageESP` | 3 | 0 | 0 | 0 | 0 | 0 |
| `MixinStashFinder` | 3 | 0 | 0 | 0 | 0 | 0 |
| `ItemQty` | 3 | 0 | 0 | 0 | 0 | 5 |
| `HudMixin` | 3 | 0 | 0 | 0 | 0 | 0 |
| `HeRotationUtils` | 1 | 0 | 2 | 0 | 0 | 9 |
| `AutoSignPlus` | 0 | 0 | 3 | 0 | 0 | 7 |
| `AutoHelmet` | 0 | 0 | 3 | 0 | 0 | 4 |
| `WorldRendererMixin` | 2 | 0 | 0 | 0 | 0 | 0 |
| `VanillaTextRendererMixin` | 2 | 0 | 0 | 0 | 0 | 0 |
| `ScreenMixin` | 2 | 0 | 0 | 0 | 0 | 0 |
| `MixinKeyboardInput` | 2 | 0 | 0 | 0 | 0 | 0 |
| `MixinClientPlayerEntity` | 2 | 0 | 0 | 0 | 0 | 0 |
| `MixinAbstractSignEditScreen` | 2 | 0 | 0 | 0 | 0 | 0 |
| `LotusHelper` | 2 | 0 | 0 | 0 | 0 | 1 |
| `VillagerType` | 0 | 0 | 1 | 0 | 0 | 4 |
| `TaskUtils` | 1 | 0 | 0 | 0 | 0 | 1 |
| `StorageWarp` | 1 | 0 | 0 | 0 | 0 | 7 |
| `Steps` | 1 | 0 | 0 | 0 | 0 | 0 |
| `RaidHelper` | 0 | 0 | 1 | 0 | 0 | 11 |
| `PosUtils` | 1 | 0 | 0 | 0 | 0 | 2 |
| `Obfuscation` | 1 | 0 | 0 | 0 | 0 | 1 |
| `MouseScrollEvent` | 1 | 0 | 0 | 0 | 0 | 6 |
| `MouseReleaseEvent` | 1 | 0 | 0 | 0 | 0 | 1 |
| `MouseDragEvent` | 1 | 0 | 0 | 0 | 0 | 1 |
| `MouseClickEvent` | 1 | 0 | 0 | 0 | 0 | 1 |
| `MosquitoCoilData` | 1 | 0 | 0 | 0 | 0 | 0 |
| `Marker` | 1 | 0 | 0 | 0 | 0 | 1 |
| `ItemWarp` | 1 | 0 | 0 | 0 | 0 | 6 |
| `HePlayerUtils` | 1 | 0 | 0 | 0 | 0 | 2 |
| `FontFix` | 0 | 0 | 1 | 0 | 0 | 8 |
| `Const` | 1 | 0 | 0 | 0 | 0 | 0 |
| `ClearUpMapping` | 0 | 0 | 0 | 0 | 1 | 9 |

## 功能变化（模块设置项）

### `AutoClearUp`
* 删除 `提取整盒物品`
* 新增 `拿取空盒数`
* 新增 `散装物品配置`

### `AutoKit`
* 新增 `拿取空盒数`

### `AutoPrinterMap`
* 删除 `打印范围`
* 新增 `自动命名`

### `EntityList`
* 删除 `玩家颜色`
* 新增 `其他玩家颜色`
* 新增 `合金玩家颜色`
* 新增 `填充不透明度`
* 新增 `末地实体`
* 新增 `渲染模式`
* 新增 `玩家数量限制`
* 新增 `连接线`
* 新增 `重点关注物品渲染`
* 新增 `钻石玩家颜色`

### `ItemClearUp`
* 删除 `排序排除格子`

### `LotusHelper`
* 新增 `服务器标识方式`
* 新增 `锁定物品栏`

### `MosquitoCoilScan`
* 删除 `服务器标识方式`

### `PreviewTool`
* 删除 `清除距离`
* 新增 `固定按键`
* 新增 `持久化缓存`
* 新增 `盒子预览`

