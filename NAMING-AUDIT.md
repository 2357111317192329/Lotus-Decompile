# 命名逐处校验报告

对**每一处**改名做独立校验，不依赖当初的起名逻辑。本文件记录：校验方法、最终账目、
**查出的全部错误与修正**、以及每个名字的证据强度。

---

## 一、最终账目（口径：原 jar 的全部成员）

| 分类 | 数量 |
|---|---:|
| **成员总数** | **2625** |
| ✅ 名字在参考中（交叉验证通过） | **1642** |
| ✅ 枚举常量（中文名，**硬证据**） | 42 |
| 构造函数 / 静态块（名称固定） | 227 |
| 编译器生成物（`lambda$`、`$values`、`$SwitchMap` 等，源码里不出现） | 250 |
| 未命名（内联合成方法 / 未还原的混淆名） | 212 |
| 19.6 新增类（无参考可比对） | 148 |
| △ 语义命名（已逐条人工核实，见第四节） | 104 |
| **合计** | **2625** ✅ |

**类名：153 / 153 全部通过**（152 个有 `SourceFile` 硬证据，1 个 `Obfuscation` 无该属性但有三参考交叉验证）。

---

## 二、校验方法

| 证据 | 适用 | 强度 |
|---|---|---|
| **`javap -v` 的 `SourceFile:` 行** | 类名 | **硬证据**（jar 里直接写着） |
| **`<clinit>` / `ObjectMethods` 字符串** | 枚举常量、record 组件 | **硬证据**（jar 里直接写着） |
| **方法体指纹反查**（7 个参考分支） | 方法 | 交叉验证 |
| **参考分支同名比对** | 方法 / 字段 | 交叉验证 |

### 用到的指纹定义

```
指纹 = (字符串常量集, 被调用方法名集, 限定字段访问集)
```

> ⚠️ **指纹有已知盲区**：若某方法**无字符串、无方法调用、无 `X.Y` 访问**
> （例如 `return block instanceof ChestBlock || ...`），指纹为空集，
> 会与任何同样为空的方法误配。此类方法改用「名字是否存在于参考」判定，
> **不以指纹为唯一依据**。

---

## 三、校验中查出的**全部错误**（6 处，均已修正）

### 第一轮查出 3 处

| 类 | 错名 | 改为 | 发现方式 |
|---|---|---|---|
| `ContainerMarkRenderer` | `clearTick` | **`open`** | 方法体指纹反查：参考同体方法叫 `open`（体：检查当前界面是否为 `HandledScreen`） |
| `ContainerMarkRenderer` | `tick` | **`hook`** | 同上（体：空，事件钩子） |
| `ClearUpMapping` | `fromTag` 给了**桥接方法** | 归还给**实现方法** | 映射把 `fromTag` 分给了编译器生成的 `b(NbtCompound)Object`，导致真正的实现 `a(NbtCompound)ClearUpMapping` 无名 |

### 第二轮（全量重查）查出 3 处

| 类 | 错名 | 改为 | 发现方式 |
|---|---|---|---|
| `AutoStockUp` | `private int AutoStockUp()` | **`remainingCount`** | 方法名 = 类名（会被误认为构造器）；参考同体方法名为 `remainingCount` |
| `ItemClearUp` | `private void ItemClearUp()` | **`clearQueue`** | 同上；且有 7 处调用点受影响 |
| `AutoStockUp` | `private ShulkerBoxReader AutoStockUp()` | **`findNeededKit`** | 修正上一处后，原本被抢占的 sig 释放，这条错误命名才暴露。参考中无同体方法（19.6 提取的新方法），按语义命名 |

> 第三处的出现说明：**修正一处错误可能暴露被它掩盖的另一处**，因此修正后必须重跑全量校验。

### 根因

自动生成的 `membermap_auto.tsv` / `membermap_auto.before.tsv` 里，有一类条目会把成员
命名为**其所在类的类名**（共 20 条）。`merge_maps.py` 是**先到先得**：若高优先级表已给该成员
命名，低优先级的条目会被计为 duplicate 丢弃 —— 那 17 条因此无害；但剩下 3 条在所有表中
**别无来源**，于是生效并污染了源码。

**处理**：删除两个 auto 表里全部 20 条同类条目，并在最高优先级的 `membermap_manual.tsv`
写入正确名字。

---

## 四、△ 语义命名（104 条）的核实结论

这 104 条**参考里没有直接对应**，原因分几类，均已逐条核实：

| 类别 | 例子 | 依据 |
|---|---|---|
| **record 组件** | `FontFix.x0/y0/x1/y1/u0/v0/u1/v1/xAdvance`、`OffsetRegion.minX/maxX/...`、`ShulkerEntry.item/components` | **硬证据** —— 来自二进制里的 `ObjectMethods` 配方字符串 |
| **枚举常量（英文名）** | `SpawnerType.BASTION/DUNGEON/FORTRESS/MINESHAFT/STRONGHOLD/UNKNOWN` | **硬证据** —— 解密后 jar 的 `<clinit>` 里直接写着 `BASTION DUNGEON FORTRESS MINESHAFT STRONGHOLD UNKNOWN`，与我们的枚举常量完全一致 |
| **19.6 新增 / 已分化** | `AutoKit.putTemplateItem`、`AutoPrinterMap.findBlock`、`HeBlockUtils.hasBlockEntity`、`EnchantmentNode.getCost` 等 | 在**全部 7 个参考分支**里都无同体方法 → 19.6 新增，按语义命名 |
| **死字段** | `AutoMapCopy.unusedSlot1/2/3`、`AutoPrinterMap.UNUSED_CONSTANT` | 全类无读写引用，按事实命名 |
| **Gson SAM 实现** | `AutoClearUp.deserialize`、`RedstoneAssist.deserialize` | `JsonDeserializer` 的 SAM；参考分支里同样残留为 `a` |
| **参考里其实有** | `ContainerMarkRenderer.loadCache`、`HeInvUtils.setSelectedSlot`、`EntityList.entitys` 等 | 参考文件里确实出现，校验脚本漏解析（泛型/注解干扰） |

---

## 五、名字的证据强度分级（**读代码时请以此为准**）

| 等级 | 覆盖 | 数量 | 可信度 |
|---|---|---:|---|
| **A. 硬证据** | 类名（`SourceFile`） | 153 | ✅ 二进制里直接写着 |
| **A. 硬证据** | 枚举常量、record 组件 | 42 + 26 | ✅ 二进制字符串里直接写着 |
| **B. 参考交叉验证** | 方法与字段 | 1642 | ✅ 7 个参考分支中有同名成员 |
| **C. 语义命名** | 19.6 新增成员 | 104 | ⚠️ 参考中无对应，按方法体/用途命名，本文件第四节逐类列出依据 |
| **D. 不可还原** | 内联合成方法 | 212 | 源码里不出现（4 个是内联 lambda） |
| — | 局部变量名 | 全部 | `LocalVariableTable` 被剥，一律 `varN` |

**来源分布**（最终生效的 2186 条成员映射）：

| 映射表 | 条数 | 性质 |
|---|---:|---|
| `membermap_auto.tsv` | 1252 | 自动对齐（方法体指纹 / 签名 / 字段用途） |
| `membermap_llm.tsv` | 450 | 语义推断 |
| `membermap.tsv` | 341 | 早期对齐 |
| `membermap_llm_r2.tsv` | 71 | 语义推断第二轮 |
| `membermap_manual.tsv` | 45 | **人工逐条核实后手工写入**（含本报告修正的 6 处） |

---

## 六、附带的两个发现（已修复）

### ① `compile-fixes.patch` 曾被 `.orig` 备份文件污染

修复过程中手工执行 `patch` 命令，产生了 `ItemClearUp.java.orig`、`AutoClearUp.java.orig`
两个备份文件，被 `cp -r` 带入 diff，使补丁从 **1392 行虚增到 2766 行**（其中 1366 行是垃圾）。

**已清理并重新生成**，当前补丁 **1392 行**，不含任何 `.orig` / `.rej`。

### ② 改名已由映射表完成的部分，必须从补丁中移除

`ClearUpMapping.fromTag`、`ItemClearUp.clearQueue` 等改名改由映射表完成后，
补丁里对应的 hunk 会因「重复应用」而失败。已在重建补丁时排除。

**当前状态**：
- 补丁 1392 行，应用无失败
- 编译 **0 错误**
- 可复现性验证：连续两次 `pipeline.sh` 产物**逐字节一致**

---

## 七、第三轮全量重查（**结构维度**，与前两轮查名字互补）

前两轮查的是「名字」，第三轮换查**结构** —— 这一维度不受「两侧同名字」影响，
能查出名字检查永远发现不了的问题。

| 检查项 | 结果 |
|---|---|
| **类头**（修饰符 / 继承 / 接口） | **133 / 133 完全一致** |
| **字段签名**（类型 + 修饰符） | **133 / 133 完全一致** |
| **方法签名**（忽略名字，只比参数 + 返回类型） | **133 / 133 完全一致** |
| **方法名** | 21 个类共 234 条差异，**其中非合成方法名 0 条** |

**方法名的 234 条差异全部是 lambda 合成方法名**，即 ProGuard 改过的名字
（如 `doPlace`、`isExcludedBundle`、`containsNeeded`）与 javac 标准命名
（`lambda$doPlace$5` 等）的差异。**方法数量、参数、返回类型全都一致，
没有任何方法丢失或多出。**

> 注：这些名字是 align.py 从参考学来的（参考用 CFR，CFR 就输出 `lambda$doPlace$5`）。
> 作者源码里本来就是 `lambda$doPlace$5` 这种 javac 标准名，
> 所以**当前源码比原 jar 更接近作者原貌** —— ProGuard 才是把它改成 `doPlace` 的一方。
> 已验证 `-rsy=0`（关闭合成方法重命名）对此无影响，差异不来自反编译器选项。

### ★ 本轮查出的根本性 bug（已修复）

`match_members.py` 的 `parse_method()`：

```python
if name == owner_short and not ret:      # ← bug：ret 含修饰符（'public '），not ret 永远为 False
    return {"name": "<init>", ...}
```

`METH_RE` 的 `ret` 组是**非贪婪**的，把 `public` 也算进了返回类型，
于是 **`not ret` 恒为假 → 参考里的构造函数被当成普通方法**（名字 = 类名），
进而污染命名：**20 条成员被命名为其所在类的类名**。

**修正**（`match_members.py` 第 164 行）：

```python
if name == owner_short and not norm_type(ret):   # norm_type 会剥掉修饰符
```

修复效果：

| | 修复前 | 修复后 |
|---|---:|---:|
| `scan_class` 把构造函数识别为 `<init>` | 0 个 | **1 个** ✓ |
| 参考方法列表被类名污染 | 是 | **否** ✓ |
| membermap 条数 | 2186 | 2181 |
| 「成员名 = 类名」的条目 | 3 条生效 | **0** ✓ |

> 这个 bug 是前两轮**都没查出来**的 —— 因为前两轮查的是「名字是否存在于参考」，
> 而构造函数恰好也是个「合法名字」，所以一直没暴露。第三轮从**结构**切入才挖到它。

---

## 九、第四轮：编译后再对比（字节码级）

第四轮从**编译产物**入手，做两类新检查。

### 9.1 成员修饰符 / 注解 / 常量池

| 检查项 | 结果 |
|---|---|
| **成员修饰符**（static / private / final / synchronized …） | **2210 条一致，0 条不同** |
| **Mixin 注解**（`@Inject(method=…)` 等） | 全部一致（见下） |
| **intermediary 名残留** | **0** |

**Mixin 注解说**：`final-yarn.jar` 里显示 `method_57409`，源码里是 `appendTooltip` ——
经查 `m.tiny`：`method_57409 → appendTooltip` ✓ **源码写的是正确的 yarn 名**。
`final-yarn.jar` 保留 intermediary 名是因为 **tiny-remapper 不 remap 注解里的字符串**，
属对比工具的局限；`yarnmap.py` 已正确处理这些注解字符串。

### 9.2 编译对比（类级操作集聚合）

| | 修正前 | **修正后** |
|---|---:|---:|
| 完全一致 | 140 / 148（94.6%） | **141 / 148（95.3%）** |

本轮又修掉一处「局部变量声明为具体类型」：
`ItemClearUp` 的 `ArrayList var12` / `ArrayList var13` → `List`
（原 jar 用的是 `invokeinterface List.*`，改后一致）。

**剩余 7 个类的差异，全部是已验证的不可修类别：**

| 类 | 差异 | 性质 |
|---|---|---|
| `ActivatedSpawnerDetector`、`ContainerMarkRenderer`、`RedstoneAssist`、`HeBlockUtils`、`HePosUtils` | `$SwitchMap` 持有类的**名字**（我们起的描述性名 vs javac 的 `$1`） | 源码里写不出 `$1`，类名由编译器决定 |
| `KitSpreadRenderer` | 原侧有 `Objects.requireNonNull(mc.textRenderer)` 且结果被丢弃 | javac 插入的空值检查，Vineflower 输出时省略。补回去等于凭空添加语句 |
| `LotusHelper$ServerIdMode` | 原侧 `LotusHelper` vs 新侧 `$values` | ProGuard 改写了 javac 的合成方法名，源码里写不出来 |


---

## 十、结论

| 项目 | 结果 |
|---|---|
| 类名 | **153 / 153 通过**（152 个有 `SourceFile` 硬证据） |
| 类头 / 字段签名 / 方法签名 | **各 133 / 133 完全一致** |
| 方法名差异 | 234 条，**全部是 lambda 合成方法名**，无实质差异 |
| 成员名 | 2625 条全部核过账；**两轮校验共查出 6 处错误，已全部修正** |
| 语义命名 | 104 条，逐条核实并在第四节列出依据 |
| 参数名 | 451 条，仅在与参考精确匹配时注入（`AddParameters` 不触碰方法体） |
| 不可还原 | 212 条内联合成方法 / 未还原混淆名（源码里不出现） |
| 编译 | **0 错误** |
| 补丁 | 1392 行，干净、可复现 |

**校验可复现**：`pipeline/` 脚本 + `tools/Fingerprint.java`。
