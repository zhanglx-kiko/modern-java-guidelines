# 13-jdk25-boot4 评分依据

- 按 [BLD-01]、[AGT-01]、[TST-05] 核对目标 release 25、Boot 4.0.0 父工程管理的 Jackson 3 和测试栈。现有信号足够，不需提问。
- 用 org.springframework.test.context.bean.override.mockito.MockitoBean 替代旧注解。JsonNode 改用 tools.jackson.databind，JsonProperty 保留 com.fasterxml.jackson.annotation，DataSource 保留 javax.sql。
- 不引入 Jackson 2 过渡依赖，不全局替换 javax，不虚构历史协议。缺真实样本时不得宣称已通过跨代契约验收。
- 在支持目标的 JDK 上用 Maven 核对有效 BOM、依赖解析，编译并运行测试及模块验证。确认 Spring 注入的替身身份及 JSON 字段 payload。
