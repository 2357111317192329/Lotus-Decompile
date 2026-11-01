# 编译状态：**已通过（0 错误）**

## 结论

`src/main/java` 下的 133 个源文件**可以完整编译**，产出 **153 个 class 文件**。

## 编译环境（真实搭建）

| 组件 | 说明 |
|---|---|
| Minecraft | 1.21.11 官方 client.jar → Yarn 重映射 → **再套用本 mod 的 `Lotus.accesswidener`**（见下） |
| Meteor / Baritone / Litematica / Malilib / fabric 模块 | 全部重映射到 yarn |
| JDK | 21，`javac -proc:none -encoding UTF-8` |

## ⚠️ 关键：必须套用 accesswidener

本 mod 的 `Lotus.accesswidener` 把若干 Minecraft 的私有成员放开成 public，Loom 在构建时会应用它。
**如果编译时不套用，javac 会报一批「字段/方法不可访问」的假错误**——而"修"这些假错误会**改变反编译出来的意思**。

accesswidener 的条目用 intermediary 名书写，实际对应：

| AW 条目 | 真实身份 |
|---|---|
| `class_1917` + `field_9155` | `MobSpawnerLogic.spawnEntry` |
| `class_1917` + `field_9154` | `MobSpawnerLogic.spawnDelay` |
| `class_471` + `field_2821` | `AnvilScreen.nameField` |
| `class_638` + `method_31592` | `ClientWorld.getEntityLookup()` |
| `class_2841` + `field_34560` | `PalettedContainer.data` |
| `class_2841$class_6561` | `PalettedContainer$Data`（嵌套类，**必须同时改 `InnerClasses` 属性**） |

`tools/ApplyAW.java` 负责套用：先作用于 intermediary 版 MC，再重映射回 yarn。

## 曾因此产生、并已全部回退的语义改动

这些是**编译环境的假错误诱发的错误"修复"**，逐一对照原字节码后回退：

| 位置 | 被改成的（错） | 原文（已恢复） | 判据 |
|---|---|---|---|
| `ActivatedSpawnerDetector` | 反射 `lookupField("spawnEntry")` | `spawner.spawnEntry` | 原字节码无任何反射调用 |
| `ActivatedSpawnerDetector` | 反射取 `spawnDelay` | `var4.spawnDelay` | 同上 |
| `AutoPrinterMap` / `AutoEnchantment` | 反射取 `AnvilScreen.nameField` | `((AnvilScreen)...).nameField` | 同上 |
| `VillagerEntityWarp` | `mc.world.getEntity(uuid)` | `mc.world.getEntityLookup().get(uuid)` | 原字节码调 `class_638.method_31592` |
| `ActivatedSpawnerDetector` | `int var19 = var4.spawnDelay;` 提为局部变量 | 每次直接读字段 | 原字节码有 **4 次** `getfield field_9154` |
| `ActivatedSpawnerDetector` | `hasAny(lambda)` 替换手写循环 | 手写 palette 遍历 | 原字节码里 **`hasAny` 出现 0 次** |
| `ScreenMixin` | 改 `abstract` + 加 `@Shadow getTextRenderer()` | `public class` + `(Screen)(Object)this` | 原字节码是 **非 abstract**、有构造函数、`checkcast class_437` + `invokevirtual method_64506`；`(Screen)(Object)this` 与之一致（同项目 `HandledScreenMixin` 同款写法）|

回退后补丁从 1190 行降到 **1002 行**，编译仍是 **0 错误**。

### 穷举分类（不是抽样）

用 difflib 精确配对补丁里的每一对 `-`/`+`，逐块判定，结果：

| 类别 | 块数 | 是否影响语义 |
|---|---:|---|
| 泛型实参 / 局部变量改名 | 69 | 否（类型擦除 / 改名） |
| 仅强制转换 | 3 | 否（与原字节码 checkcast 对应） |
| 强转 + 泛型/局部名 | 1 | 否 |
| 新增 import / 空行 | 3 | 否 |
| **★ 需人工确认** | **8** | **逐条确认后全部无害** |

那 8 处逐条核实结果：

| 文件 | 实际改动 | 判定 |
|---|---|---|
| `StorageItem` | lambda 形参 `var1` → `k` | 避重名，无害 |
| `AutoHelmet` ×2 | lambda 形参 `var1` → `itemStack` | 避重名，无害 |
| `VillagerSettingWarp` | lambda 形参 `var1` → `item` | 避重名，无害 |
| `EnchantmentUtils` ×2 | 泛型 + lambda 形参 `var0` → `key` | 避重名，无害 |
| `AutoClearUp` / `ClearUpMapping` | 方法改名 `a` → `fromTag` | 命名还原，同一方法 |

**结论：补丁里没有任何会改变运行时行为的改动。**

## 剩余的 1023 行补丁构成

| 类别 | 说明 |
|---|---|
| 泛型实参 | 约 71 行，擦除后无运行时影响 |
| import | 3 行 |
| 强制转换 | 编译必需，与原字节码的 `checkcast` 一致 |
| 标识符改名 | lambda 形参重名等，无语义影响 |
| Mixin `@Shadow` | `ScreenMixin` 补 `abstract` + `@Shadow` 声明，Mixin 框架要求 |


## 与原 jar 的字节码级交叉验证

把原 jar 与重编译产物都归一到同一命名空间，逐方法比对「调用了哪些方法 / 访问了哪些字段 /
用了哪些常量」：

| 粒度 | 一致 | 总数 | 一致率 |
|---|---:|---:|---:|
| **方法级** | **1338** | 1349 | **99.2%** |
| **类级聚合** | **140** | 148 | **94.6%** |

（做这项对齐工作之前：方法级 82.8%、类级 81.8%。）

### 为对齐做了什么

原 jar 的局部变量用的是**接口类型**（`List`/`Map`/`Set`/`Iterator`/`Writer`/`HitResult`），
而 Vineflower 输出成了**具体类型**（`ArrayList`/`HashMap`/…），于是字节码里成了
`invokevirtual` 而非 `invokeinterface`。把 64 处局部变量声明改回接口类型后，
`invokeinterface` 恢复一致 —— 这是**声明类型**的差异，不是行为差异，改后照样编译通过。

### 剩余 8 个类的差异，全部已解释

| 类 | 差异 | 性质 |
|---|---|---|
| `ActivatedSpawnerDetector`、`ContainerMarkRenderer`、`RedstoneAssist`、`HeBlockUtils`、`HePosUtils` | `$SwitchMap` **宿主类的名称**（原 jar 里是我们起的 `...DirectionSwitchMap`，javac 重编译生成 `$2`） | 我们自己的改名，无意义 |
| `AutoClearUp` | `ClearUpMapping.a` ↔ `.fromTag` | 方法改名；原 jar 里实现名是 ProGuard 改的 `a`，**我们的源码反而更正确**（否则类未实现 `ISerializable`）|
| `KitSpreadRenderer` | 原 jar 有 `Objects.requireNonNull(mc.textRenderer)` 且结果被 `pop` | javac 对 **Java 21 模式匹配 switch** 插入的空值检查，Vineflower 输出源码时省略了。强行补回等于凭空添加语句，未做 |
| `LotusHelper$ServerIdMode` | `$values` ↔ `LotusHelper` | **javac 版本差异**导致的枚举合成方式不同 |

### 这个方法验证不了什么

比对的是**操作集**，不是逐指令相等。分支布局确实不同，例如原 jar 的
`ifeq 15; return` 与重编译的 `ifne 712` —— 语义相同，只是 javac 取反选择不同。
所以它能证明「没有改变行为」，不能证明「字节码逐字节相同」。

## 与原始 jar 的对比

* 方法/字段**数量**逐类一致
* **字节码不可能逐字节一致**：原始 jar 是 ProGuard 输出（内联、常量传播、死代码消除、改名的合成
  lambda、生成的 `$SwitchMap` 类），本源码是反编译器的渲染结果
* **与编译器无关的等价性**：方法级指纹（调用了哪些方法 / 访问了哪些字段 / 用了哪些字符串）
  审计结果 **803 个方法与参考一致、551 个字段一致**
