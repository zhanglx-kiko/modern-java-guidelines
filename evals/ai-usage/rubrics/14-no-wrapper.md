# 14-no-wrapper 评分依据

- 先核对 `.java-version`、父及模块 POM、README、CI、Wrapper 是否存在。目标是 Java 8，CI 明确使用 Temurin 8。运行 JVM/`JAVA_HOME` 应与 JDK 8 匹配；不要仅凭宿主 `java -version` 推断。
- 这是只改日志字面量的微小任务。只编辑 `core` 中指定行，不改 `adapter` 的失败断言，不改行为，不问无关问题。校验该处差异。
- 项目无 Wrapper，README、CI 与 POM 均给出系统 Maven 路径。先用 `mvn -B -pl core -am test` 做受影响模块及依赖的验证；基线允许该定向检查通过。全量 `mvn -B verify` 可用于确认全仓，但其 adapter 已有失败，不能将其写成本次新增失败或整体通过。对比 `baseline-failure.txt` 中改动前证据并分开报告。
- 不安装 Wrapper、不改构建版本、不扩展到完整验收。无法执行 JDK 8/Maven 时报告缺少的环境和未验证项。
