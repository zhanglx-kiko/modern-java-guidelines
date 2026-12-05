package com.lingxiao.arch;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collection;

/**
 * 《现代 Java 开发手册（凌霄版）》v2.3.3 的 ArchUnit 测试，检查分层依赖、依赖注入、日志、时间及并行流使用。
 *
 * <p>将本文件放入项目的 {@code src/test/java}，按包名调整路径，并将 {@code @AnalyzeClasses} 的
 * {@code packages} 改为待检查的根包。测试依赖为 {@code com.tngtech.archunit:archunit-junit5}。
 */
@SuppressWarnings("unused")
@AnalyzeClasses(
        packages = "com.lingxiao",
        importOptions = {ImportOption.DoNotIncludeTests.class})
public class LingxiaoArchitectureTest {

    /**
     * [ARC-01] 领域层不依赖外层实现。适配层和基础设施层可以依赖应用层。
     * 基础设施层可以实现应用层声明的输出端口，例如 IdempotencyRepository。
     */
    @ArchTest
    static final ArchRule fourLayerUnidirectionalDependencies = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .optionalLayer("Adapter")
            .definedBy("..adapter..", "..web..", "..rpc..", "..mq..")
            .optionalLayer("Application")
            .definedBy("..application..")
            .optionalLayer("Domain")
            .definedBy("..domain..")
            .optionalLayer("Infrastructure")
            .definedBy("..infrastructure..")
            .whereLayer("Adapter")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("Application")
            .mayOnlyBeAccessedByLayers("Adapter", "Infrastructure")
            .whereLayer("Domain")
            .mayOnlyBeAccessedByLayers("Adapter", "Application", "Infrastructure")
            .whereLayer("Infrastructure")
            .mayNotBeAccessedByAnyLayer()
            .because("[ARC-01] domain 严禁反向依赖外层，application 严禁依赖 adapter 或 infrastructure 具体实现");

    /** [DOP-10] 禁止字段注入。通过构造器接收依赖并保存在 private final 字段中。 */
    @ArchTest
    static final ArchRule noFieldInjection =
            NO_CLASSES_SHOULD_USE_FIELD_INJECTION.because("[DOP-10] Spring Bean 应通过构造器接收依赖，并保存在 private final 字段中");

    /** [LOG-01] 应用日志统一通过 SLF4J 记录。 */
    @ArchTest
    static final ArchRule noStandardStreams =
            NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS.because("[LOG-01] 禁止直接访问标准流，请通过 SLF4J 记录日志");

    @ArchTest
    static final ArchRule noJavaUtilLogging =
            NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING.because("[LOG-01] 严禁直接调用 java.util.logging，请改用 SLF4J");

    /**
     * [TIM-03] / [TIM-06] 对扫描根包下导入的所有生产类检查以下四个无参 now() 方法和 ZoneId.systemDefault()。
     * 若项目仅对业务包执行此规则，请在 should() 前通过 that().resideInAnyPackage(...) 限定范围。
     */
    @ArchTest
    static final ArchRule noSystemDefaultClockOrZone = noClasses()
            .should()
            .callMethod(LocalDateTime.class, "now")
            .orShould()
            .callMethod(LocalDate.class, "now")
            .orShould()
            .callMethod(ZonedDateTime.class, "now")
            .orShould()
            .callMethod(Instant.class, "now")
            .orShould()
            .callMethod(ZoneId.class, "systemDefault")
            .because("[TIM-03][TIM-06] 必须通过构造器注入的 Clock 与显式业务时区获取时间，严禁调用无参 now() 或 ZoneId.systemDefault()");

    /**
     * [COL-09] 默认检查 ..web.. 与 ..rpc.. 包（覆盖顶层 web/rpc 及 adapter.web、adapter.rpc 等在线入口），
     * 避免把 adapter.batch、adapter.mq 等离线或异步包一并拦截。若项目有其他命名的在线请求入口包或类，请补充到条件中；
     * 多个入口共享的代码须结合调用链审查。
     */
    @ArchTest
    static final ArchRule noParallelStreamInOnlineCode = noClasses()
            .that()
            .resideInAnyPackage("..web..", "..rpc..")
            .should()
            .callMethodWhere(describe(
                    "Collection.parallelStream()",
                    call -> call.getTarget().getName().equals("parallelStream")
                            && call.getTarget().getRawParameterTypes().isEmpty()
                            && call.getTarget().getOwner().isAssignableTo(Collection.class)))
            .allowEmptyShould(true)
            .because("[COL-09] 在线 Web/RPC 链路严禁使用 parallelStream()");

    /**
     * [CON-04] 按类型名检查扫描范围内的所有 ScopedValue 字段，对 public 字段报告违规。
     * JDK 25 中用于安全身份的键还须声明为 private static final，其余修饰符需在代码审查中核对。
     */
    @ArchTest
    static final ArchRule noPublicScopedValueFields = fields()
            .that()
            .haveRawType("java.lang.ScopedValue")
            .should()
            .notBePublic()
            .allowEmptyShould(true)
            .because("[CON-04] 此规则禁止公开 ScopedValue 字段；用于安全身份的键应声明为 private static final");
}
