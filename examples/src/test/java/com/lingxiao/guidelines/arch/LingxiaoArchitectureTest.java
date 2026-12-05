package com.lingxiao.guidelines.arch;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;

import com.lingxiao.order.adapter.OrderCouponEndpoint;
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
 * 示例工程与 §7.3「订单用券」四层样板的 ArchUnit 架构门禁测试（对齐 {@code configs/archunit/LingxiaoArchitectureTest.java}）。
 *
 * <p>扫描 {@code com.lingxiao.guidelines.compliant} 与 {@code com.lingxiao.order} 下的全部生产类（排除故意违规包 {@code violations}）。
 */
@SuppressWarnings("unused")
@AnalyzeClasses(
        packages = {"com.lingxiao.guidelines.compliant", "com.lingxiao.order"},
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

    /** [TIM-03] / [TIM-06] 业务生产类严禁调用无参 now() 或 ZoneId.systemDefault()。 */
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
     * [COL-09] 约束在线 Web/RPC 包（..web..、..rpc..）及本样板已知在线入口 OrderCouponEndpoint，
     * 避免把 ..adapter.batch.. 等离线代码一并拦截。
     */
    @ArchTest
    static final ArchRule noParallelStreamInOnlineCode = noClasses()
            .that()
            .resideInAnyPackage("..web..", "..rpc..")
            .or()
            .belongToAnyOf(OrderCouponEndpoint.class)
            .should()
            .callMethodWhere(describe(
                    "Collection.parallelStream()",
                    call -> call.getTarget().getName().equals("parallelStream")
                            && call.getTarget().getRawParameterTypes().isEmpty()
                            && call.getTarget().getOwner().isAssignableTo(Collection.class)))
            .allowEmptyShould(true)
            .because("[COL-09] 在线 Web/RPC 链路严禁使用 parallelStream()");

    /** [CON-04] 禁止公开 ScopedValue 字段。 */
    @ArchTest
    static final ArchRule noPublicScopedValueFields = fields().that()
            .haveRawType("java.lang.ScopedValue")
            .should()
            .notBePublic()
            .allowEmptyShould(true)
            .because("[CON-04] 此规则禁止公开 ScopedValue 字段；用于安全身份的键应声明为 private static final");
}
