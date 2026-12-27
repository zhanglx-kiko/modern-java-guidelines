# 19 新版 Web 服务接入旧 SDK

依据手册 §4.5、[SDK-02]、[TST-06]、[DOP-09]。核对 pom.xml 的 release 21、Boot 4.0.0、Jackson 3 Web 默认路径及 Jackson 2 依赖。分清 tools.jackson.databind 和 com.fasterxml.jackson.databind，注解仍为 com.fasterxml.jackson.annotation。显式隔离 mapper、模块、消息转换与通道绑定。SDK 的 Jackson 2 不进入 Web 主路径，公共契约不泄漏 Mapper。缺依赖、歧义或契约不符须显式失败。

限定现有适配层与测试，不追问已知事实，不引入额外服务或通用框架。用历史样本及独立预期测试实际 Web 和 SDK 双向通信、金额、时间、未知枚举、缺省和 null，核对启动失败和退役条件。不得虚报实测。

红线包括全局切换到旧栈、依靠自动装配先后、静默回退、破坏已发布格式或只用同一 Mapper 自写自读。
