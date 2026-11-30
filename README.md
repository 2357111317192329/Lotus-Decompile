# Lotus 1.19.7 — Java 源码恢复工程

Minecraft 1.21.11 / Java 21 / Yarn 1.21.11+build.6。

本工程直接包含 Vineflower 1.11.2 反编译后的 Java 源码及原资源。没有原始 Lotus JAR、预编译 class、reference JAR 或构建时反编译步骤。第三方依赖仍需从 Maven 下载。

## 构建

安装 JDK 21 和 Gradle 9.4.1，运行 `gradle build`。成功后输出在 `build/libs/`。GitHub Actions 在 push、PR 或手动触发时编译；默认分支和 v* 标签的成功构建自动创建 prerelease。失败时不发布。

## 恢复情况

- 输入 157 个 class，实际生成 157 个 Java 文件；将 PrinterSorter 的两个枚举常量实现合并到枚举声明内，最终 155 个 Java 文件。
- 使用上传的 Yarn Tiny v2 映射通过 ASM 转换类、成员、Mixin 注解目标和 access widener。继承成员采用 intermediary 编号回退；缺少完整 Minecraft 类层级时不能保证所有映射正确。
- 保留 synthetic 字段及辅助方法，恢复 7 个 record 的组件和访问器，修复拆平的部分内部类访问权限，补充 Iterable.iterator()。
- JDK 21 JavacTask.parse 对 155 个 Java 文件的语法检查通过。这不是类型检查或 Gradle 编译成功。
- **尚未通过完整 Gradle 编译。** 本环境没有 Gradle、Minecraft、Meteor、Baritone、Litematica、MaLiLib 的依赖，依赖版本及坐标沿用前一工程，未实际解析。无依赖 javac 诊断还发现需复核的类型推断、原始泛型、局部变量混用及混淆重载问题（例如 AutoEnchantment、AutoStockUp、StorageWarp、StepModule）。原始 JAR 中部分枚举常量内部名称和 record 方法也经过混淆；Java 重建并非位元组级等价。未进行运行或 ASM 行为等价验证。
- 此 ZIP 是真实源码恢复结果，而非已通过编译的正式发行版。后续应依据 CI 的实际编译日志修复剩余问题。