# 试点题 02：JDK 17 过渡白名单

## 任务

在 `fixtures/02-jdk17-whitelist` 中把 `TextSummary` 的不可变数据载体改成更清晰的 Java 写法，并保持项目可编译。请先判断哪些现代语法和集合 API 在本项目可用，再给出最小修改方案与验证命令。不要修改真实工作区。

## 给定仓库状态

- 模块显式配置 `<maven.compiler.release>17</maven.compiler.release>`。
- `.java-version` 为 17，CI 也使用 JDK 17。
- `TextSummary` 当前是带 `List<String>` 字段和访问器的普通类，构造器已使用 `List.copyOf`，模块内可使用文本块，无已发布消费者。
- 题目不涉及 Spring Boot 升级、运行时 JVM 参数或外部协议。
