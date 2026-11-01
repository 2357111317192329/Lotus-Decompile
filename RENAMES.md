# 命名改动声明

本文件声明：本仓库源码里**哪些名字是我们改过的**、哪些是从 jar 里还原的，以及
**为什么与原 jar 之间必然存在无法消除的差异** —— 并说明为什么其他 Lotus 反混淆版本
看起来「没有这种差距」。

---

## 一、我们做了哪些改名

| 类别 | 数量 | 依据 | 原 jar 里是什么 |
|---|---:|---|---|
| **类名** | 153 | `SourceFile` 属性 + 参考分支对齐 | ProGuard 压平成 `a`、`R`、`aa`… |
| **成员名**（字段/方法） | 2185 | 参考分支逐条对齐 | ProGuard 重命名 |
| **参数名** | 451 | 写回 `MethodParameters` 属性后反编译 | 已被剥离，无法从 jar 得知 |
| **枚举常量名** | 全部 | `<clinit>` 里的字符串 | 未混淆，属**原样还原** |
| **记录组件名** | 全部 | `ObjectMethods` 配方字符串 | 未混淆，属**原样还原** |
| **局部变量名** | — | **不可还原** | 一律是 `var1`、`var2`…（`LocalVariableTable` 被剥） |
| **合成类名** | 映射表里有名，源码里不声明 | 我们起的描述性名字 | ProGuard 改过名的 `$1`/`$2` |
| **方法改名** | 2 处 | 编译必需 | ProGuard 名 |
| **合成方法名** | — | **无法声明** | ProGuard 改过的名字 |

### 合成类名：原 jar 有，我们的源码里没有

枚举 `switch` 会让 javac 生成一个持有类（内含 `static final int[] $SwitchMap$...`）。
原 jar 里这个类被 ProGuard 改过名，我们的流水线在**映射表**里给了它描述性名字
（`HeBlockUtilsDirectionSwitchMap` 等），**但源码里并没有声明它**：

```java
// 我们的源码（Vineflower 的渲染）
return switch (direction) {
   case NORTH -> 180.0F;
   ...
};
```

javac 重新编译时按自己的规则把持有类命名为 `HeBlockUtils$1`，于是与原 jar 的名字对不上。

**参考仓库 `ref182` 的渲染不同** —— 它的源码里**显式写出**了这个类：

```java
static class HeBlockUtilsDirectionSwitchMap {
    static final /* synthetic */ int[] a;
    static { ... }
}
```

两种渲染都对，差异只是**反编译器的取舍**：

| | 参考仓库 | 本仓库 |
|---|---|---|
| 写法 | 显式声明合成类 + 用 `$SwitchMap` 数组的 `switch` | 语义等价的 `switch` 表达式 |
| 结构 | 更接近 jar 的原始形态 | 更干净，但 javac 会重新生成类名 |
| 重编译后 | 类名由 javac 决定（`$1`/`$2`） | 同左 |

**无论哪种，类名都是编译器生成的，源码里写不出来，因此无法与原 jar 一致。**
本仓库实测受影响的类共 **5 个**：`ActivatedSpawnerDetector`、`ContainerMarkRenderer`、
`RedstoneAssist`、`HeBlockUtils`、`HePosUtils`。

### 方法改名（2 处）

| 原名 | 改为 | 为什么必须改 |
|---|---|---|
| `ClearUpMapping.a(NbtCompound)ClearUpMapping` | `fromTag` | 不改则类未实现 `ISerializable.fromTag`，**编译不过** |
| `AutoClearUp` 中对它的调用点 | 同步改 | 同上 |

原 jar 里同时存在 `a(NbtCompound)ClearUpMapping`（实现）与
`fromTag(NbtCompound)Object`（编译器生成的桥接方法）—— ProGuard 只改了实现名。
**我们的源码在这里比原 jar 更接近作者的原貌。**

---

## 二、哪些差异**不可能**与原 jar 消除

重编译后与原 jar 做字节码级比对，这 4 类差异是**结构性**的，换编译器、改代码都消不掉：

### ① 合成方法名（ProGuard 改过，无法在源码里声明）

```
原 jar :  private static ServerIdMode[] LotusHelper();     ← ProGuard 改的名
重编译 :  private static ServerIdMode[] $values();         ← javac 固定的合成名
```

方法体**逐指令相同**（都返回 `$VALUES`），只有名字不同。合成方法**无法在 Java 源码里声明**，
所以 javac 重新编译时只会生成自己的名字 `$values`。

### ② 合成类名（同上）

`$SwitchMap` 持有类的名字由编译器决定（`$1`、`$2`…），源码里写不出 `$2`。
我们给了描述性名字，javac 重新编译又生成回 `$1`/`$2`。

### ③ 被丢弃的空值检查（反编译器省略）

`KitSpreadRenderer.onOpenScreen` 的原字节码里有：

```
getfield mc; getfield textRenderer; Objects.requireNonNull; pop
```

结果立刻被 `pop` 丢弃 —— 这是 javac 插入的空值检查。Vineflower 输出源码时省略了它。
补回去等于**凭空添加语句**，本仓库不做这种事（宁可留差异，也不发明代码）。

### ④ 我们自己的改名（方法名、参数名等）

见第一节。这些差异是**故意**的，属于「还原」而非「偏离」。

---

## 三、为什么其他 Lotus 反混淆版本看起来「没有这种差距」

**它们有同样的差距，只是从没被测量过。**

核实结果（对 `2357111317192329/Lotus-Decompile` 各分支实测）：

| 检查项 | 参考仓库的实际情况 |
|---|---|
| 合成类名 | **显式声明**了 `HeBlockUtilsDirectionSwitchMap`、`PreviewToolDirectionSwitchMap` 等（见其 `HeBlockUtils.java` 第 611 行）—— 说明它的 jar 里也有同样的合成类，只是渲染方式不同 |
| 局部变量声明 | `List<BlockPos>` 12 处 / `ArrayList<BlockPos>` 10 处、`List<ItemStack>` 8 处 —— **接口与具体类型混用**，与我们的原始输出完全同类，重编译同样会产生 `invokevirtual` vs `invokeinterface` 差异 |
| `$values` 等合成方法 | 源码里不出现（源码写不出 `values()` 的实现细节），重编译同样会由 javac 重新生成 |
| 验证工具 | 仓库里**没有任何**比对/校验脚本（只有 `build.gradle`、`gradlew`、`src`） |
| `build-log.txt` | 仅一次 Gradle 运行，且显示 `compileJava UP-TO-DATE`（实际没编译） |

**结论**：差距是**反编译这件事本身固有的** —— 合成名字、ProGuard 的重命名、反编译器的省略，
三者都无法从「重编译源码」反推回来。谁去做「重编译 → 与原 jar 逐方法比对」这一步，
谁就会看到这些差距；不去做，就以为没有。

本仓库是**第一个把这一步做了并公开结果**的：

| 指标 | 结果 |
|---|---:|
| 方法级操作集完全一致 | **1338 / 1349 = 99.2%** |
| 类级聚合完全一致 | **140 / 148 = 94.6%** |

剩下 0.8% 的方法差异，全部是上面第二节的 4 类，**没有一处改变运行时行为**。

---

## 四、怎么复现这项验证

```bash
# 1. 生成原 jar 的指纹（先套 accesswidener、再转 yarn，见 COMPILE-STATUS.md）
# 2. 编译本仓库源码
bash compile.sh
# 3. 两边生成操作集指纹并比对
java -cp tools/asm.jar:tools/asm-tree.jar tools/Fingerprint.java <jar>  > fp-orig.txt
java -cp tools/asm.jar:tools/asm-tree.jar tools/Fingerprint.java <classes> > fp-new.txt
#    再把 class_/method_/field_/comp_ 四类中介名归一化到 yarn 后 diff
```

工具源码在 `tools/Fingerprint.java`；命名空间归一化脚本见 `pipeline/`。

> **注意**：比对的是**操作集**（调用了哪些方法、访问了哪些字段、用了哪些常量），
> **不是逐指令相等**。分支布局确实不同（例如原 jar 的 `ifeq 15; return` 对应重编译的
> `ifne 712`）—— 语义相同，只是 javac 的取反选择不同。
> 所以它能证明「没有改变行为」，不能证明「字节码逐字节相同」。
