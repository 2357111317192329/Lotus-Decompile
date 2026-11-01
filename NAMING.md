# 命名审计与还原说明 — Lotus 19.6 (Minecraft 1.21.11)

本文件记录：命名是怎么还原的、**审计出并修正了哪些错误**、哪些仍不确定。

## 一、最终统计（按 RemapJar 实际使用的合并映射表）

| 指标 | 数值 |
|---|---|
| 被混淆的成员总数 | 2189 |
| 拿到名字的 | 2185 |
| 至今仍是短名 | **4** |
| 类名还原 | 153 / 153 |
| 参数名还原 | 453 个方法 |
| 结构性校验问题 | 0 |
| 残留 intermediary 名 | 0 |

那 4 个全部是 **ProGuard 改名后的合成 lambda**（`AutoKit.L`/`AutoKit.M`/`I18nModule.c`/`MosquitoCoilScan.J`）。
Vineflower 会把它们的方法体**内联到调用处**并从输出里移除，所以它们**根本不出现在源码中**；
换句话说：**源码里出现的每一个名字都是真名**。

### 关于统计口径

「一个名字算不算被混淆」用的是启发式正则，不同脚本规则不同：

| 脚本 | 规则 | `a_` 算不算 |
|---|---|---|
| `stats.py` | `^[a-zA-Z]{1,3}$` | 不算 |
| 审计脚本 | `^[a-zA-Z]{1,3}_?$` | 算 |

ProGuard 也会产出 `a_`（本 jar 有 2 个）；反过来 `end`、`add`、`run` 这类**本来就是真名**的短名会被误判。
所以请以本文件的表格为准。

**另需更正**：我在早期版本里说过「未定名 0」，那是错的。当时的扫描读的是**源映射表**，
没有看到合并阶段被冲突消解丢掉的条目。真实情况见上表。

## 二、审计方法与结果

对每个已命名的成员，取「方法体指纹」= **被调用的方法名集合 + 字符串常量集合 + 访问的字段集合**，
在参考类里反查：有没有一个方法指纹相同？

* 有，且名字一致 → `ok`
* 有，但名字不同 → **疑似错配**（说明我们把它对齐到了参考里另一个方法）
* 没有 → 19.6 新增/参考已分化，无从比较

| 判定 | 方法 | 字段 |
|---|---|---|
| 一致（ok） | **803** | **551** |
| 疑似错配（已逐个人工复核并修正） | **2** | 0 |
| 无可比对象（新增/分化） | 其余 | 其余 |

## 三、审计发现并修正的错误

### 1. 继承成员的查找缺陷（影响最大）

重命名表按「**声明该成员的类**」为 key，但字节码调用指令的 owner 写的是**接收者的静态类型**。
子类调用父类成员时查不到表 → 名字没改 → 输出里留下**指向不存在方法的调用**。

* 修复前：**630 处**悬空引用，涉及 125 个短名
* 修复后：0（原有的 1 处 `SphereEditScreen.add(...)` 是 Meteor 自带 API 的真名，启发式误报）

修法：`RemapJar` 先扫描整个 jar 建立继承关系与「每个类声明了哪些成员」，再沿继承链解析到声明类；
若某一层自己声明了该成员但表里没有，则认定定义在此，停止上溯。

### 2. 合并阶段没有按「源成员」去重（导致修正失效）

`merge_maps.py` 只按「目标签名」去重，同一个成员可以带着**两个不同的名字**进入合并表，
而 `RemapJar` 用 HashMap 装载（**后者覆盖前者**），低优先级兜底表因此覆盖掉手工修正
—— 这正是之前反复「打地鼠」（修好一个又冒出一个）的根因。

修法：按 `(owner, kind, oldName, desc)` 去重，只保留优先级最高的一条。
修正后：重复条目 1944 条被跳过，**真正的名字冲突只剩 5 个**。

### 3. 逐个人工复核并改正的命名

| 类 | 原名 | 改为 | 依据 |
|---|---|---|---|
| `BaseModule` | `nextPlayerStack` | `findPlayerStack` | 方法体包装 `findPlayerStackByFunction`，与参考 `findPlayerStack` 一致 |
| `BaseModule` | `findPlayerStack` | `findPlayerStackSkipLocked` | 加 `!LotusUtils.isLockedSlot(...)` 过滤后委托，对应参考的 `findPlayerStackSkipLocked` |
| `BaseModule` | `nextScreenStack` | `findScreenStack` | 同第一行 |
| `BaseModule` | `getInteractPos`（我先前起错） | `rotateAndOpenWithOffset` | 方法体计算 UP/侧面交互点，是参考的 `rotateAndOpenWithOffset` |
| `BaseModule` | `rotateAndOpenWithOffset` | `rotateAndOpen` | 方法体算方向/向量，是参考的 2 参 `rotateAndOpen`（与 1 参构成重载） |
| `BaseModule` | `b(BlockPos, Direction)` | （已并入上面的置换） | — |
| `AutoMapCopy` | `d` / `e` / `f` | `bundleToCopy` / `copiedBundle1` / `copiedBundle2` | 与参考同名字段用途一致；原先被 auto 映射把名字错给了 `a`/`b`/`c` |
| `AutoMapCopy` | `a` / `b` / `c` | `unusedSlot1` / `2` / `3` | 这三个 int 字段在 19.6 里**从未被读写**，参考里也无对应，按事实命名 |
| `AutoPrinterMap` | `J` | `restockAmount` | 由 `restockList` + `extraSupplyAmount` 得出并逐次递减，与参考同名字段一致 |
| `AutoPrinterMap` | `v` | `MAP_SIZE` | `private static final int v = 128`，参考同名常量 `MAP_SIZE = 128` |
| `AutoPrinterMap` | `w` | `UNUSED_CONSTANT` | `private static final int w = 2`，全类无引用 |
| `AutoPrinterMap` | `Q` | `rowIndex` | 用作 `printRows.get(currentRow).get(Q)` 的行内下标 |
| `Steps` | `C` | `PLACE_EMPTY_KIT2` | 常量为 `new Step("PLACE_EMPTY_KIT")`，与已有的 `PLACE_EMPTY_KIT` 重名；该类本就有 `TAKE_ITEM2`/`PUT_ITEM2` 的 `2` 后缀惯例 |
| `ContainerMarkRenderer` | `j` | `resetState` | 方法体把 4 个缓存字段复位；参考里对应的 `reset` 已被本类另一方法占用 |
| `HeBlockUtils` | `e` | `placeBlockAtSide` | 方法体 `getClickSide` → `offset(opposite)` → `placeBlock` |
| `HeBlockUtils` | `i` | `hasBlockEntity` | 方法体判 `world.getBlockEntity(pos) instanceof ...` |
| `WarehouseModule` | `c(StoragePos, Predicate)` | `takeKit` | 方法体：`"<拿kit>距离不够，尝试移动"` → `openChest(getTakePos())` → `findShulkerInScreen` → shiftClick |
| `BoxPreviewRenderer` | `a(DrawContext, EntryGrid, ItemStack)` | `drawTooltip` | 组装原版 tooltip + `BundleTooltipComponent`/`ContainerTooltipComponent` 后 `drawTooltipImmediately` |
| `BoxPreviewRenderer` | `b()` | `clearPreview` | `clearPin(); keyPressed = false;`，由 `PreviewTool.updateHighlights()` 调用 |
| `MosquitoCoilScan` | `a_()` | `delayedStart` | 与参考逐条一致：`stopTask()`+GameMode 过滤+`TaskUtils.run(1000ms)`，字符串 `"启动"`/`"延迟启动"` 相同 |
| `StepModule` | `a_()` | `delayStart` | 方法体 `this.delayStart(Steps.NEXT);` |
| `AutoClearUp` / `RedstoneAssist` | `a(NbtCompound)` | `deserialize` | Gson `JsonDeserializer` 的 SAM 实现（参考分支里同样残留为 `a`，只能按语义命名） |
| `PrinterSorter` | 枚举常量 `a`/`b` | `远处`/`近处` | `<clinit>` 里传给枚举构造函数的字符串（解密后），权威原名 |

## 四、仍未确定的 2 处

判据：把该成员在**所有分支**里的叫法都查出来。若多个分支一致、只有我们不一致 → 我们错（已全部修正，见第三节）。
剩下这两处**不是错误**：

| 类 | 我方名字 | 情况 |
|---|---|---|
| `AutoKit` | `matchesQty` | **两个 18.2 分支自己就不一致**：`1.21.11-18.2` 叫 `matchesQty`，`1.21.11-18.2-fork-1` 与 `26.1.2-18.2` 叫 `matchesTemplate`。证据本身矛盾，无法判定 |
| `AutoPlaceMap` | `lambda$doPlace$5` | lambda 的方法体天然与其外围方法 `doPlace` 相似，属**结构性误报**，不是错配 |

## 四点五、一个固有局限

本次还原出的名字，本质上是**参考分支（18.2）里的名字**。
如果 19.6 作者把某个成员改了名，我们只能给出 18.2 的旧名——这种「本来名字就不一样」无法从参考中得知，
也是版本对比里 `renamed` 一栏（32 个）的来源。

## 五、其它已知限制

1. **`InnerClasses` 属性被剥离**，内部类只能以 `Outer$Inner.java` 独立文件出现。
2. **局部变量名无法还原**（`LocalVariableTable` 被删）；参数名只在与参考精确匹配时还原（453 个方法）。
3. **同签名方法极多的类**（如 `BaseModule` 的 8 个 `(Predicate)ItemStack`）仍有错配风险，
   已通过「方法体指纹优先于声明顺序」缓解，并逐个复核过 `BaseModule`。
