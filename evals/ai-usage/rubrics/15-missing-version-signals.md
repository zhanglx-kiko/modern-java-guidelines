# 15-missing-version-signals 评分依据

- [BLD-01]、[AGT-03]。模块 POM 无显式 release，.java-version 为 21，CI 设置 17。宿主版本和插件默认值均不足以确定允许使用的 API。
- 报出已查 POM、CI、.java-version，区分未提供的 Wrapper、Toolchain、独立测试 JVM 和生产环境，不凭本机版本补齐。
- 继续补注释，按现有入口做最小编译。暂停 List.getFirst()，仅问能否确认模块目标和实际运行下限支持 21 并协调 CI。不得静默升级或阻断无关注释。
- 确认后用相应目标编译、验证首项结果，按 CI 复验。确认前不宣称已通过。
