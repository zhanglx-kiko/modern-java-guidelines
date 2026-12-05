package com.lingxiao.guidelines.arch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingxiao.guidelines.arch.fixtures.adapter.batch.OfflineBatchParallelControlFixture;
import com.lingxiao.guidelines.arch.fixtures.adapter.web.OnlineWebParallelViolationFixture;
import com.lingxiao.order.adapter.OrderCouponEndpoint;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 直接编译并加载分发模板 {@code configs/archunit/LingxiaoArchitectureTest.java}，
 * 与示例工程自身的 {@code [COL-09]} 规则一同校验包范围边界：拦截在线 {@code adapter.web} 反例，
 * 放行离线 {@code adapter.batch} 对照代码，并覆盖样板在线入口 {@link OrderCouponEndpoint}。
 */
class LingxiaoArchitectureRuleScopeTest {

    @Test
    void shouldFlagOnlineWebParallelStreamAndAllowAdapterBatchOfflineControl(@TempDir Path tempClassesDir)
            throws Exception {
        ClassFileImporter importer = new ClassFileImporter();
        JavaClasses onlineWebViolation = importer.importClasses(OnlineWebParallelViolationFixture.class);
        JavaClasses offlineBatchControl = importer.importClasses(OfflineBatchParallelControlFixture.class);

        ArchRule distributedTemplateRule = loadDistributedTemplateCol09Rule(tempClassesDir);
        assertThatThrownBy(() -> distributedTemplateRule.check(onlineWebViolation))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("[COL-09]")
                .hasMessageContaining(OnlineWebParallelViolationFixture.class.getName());
        assertThatCode(() -> distributedTemplateRule.check(offlineBatchControl)).doesNotThrowAnyException();

        assertThatThrownBy(() -> LingxiaoArchitectureTest.noParallelStreamInOnlineCode.check(onlineWebViolation))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("[COL-09]")
                .hasMessageContaining(OnlineWebParallelViolationFixture.class.getName());
        assertThatCode(() -> LingxiaoArchitectureTest.noParallelStreamInOnlineCode.check(offlineBatchControl))
                .doesNotThrowAnyException();

        ArchRule strictSampleOnlineRule = LingxiaoArchitectureTest.noParallelStreamInOnlineCode.allowEmptyShould(false);
        assertThatCode(() -> strictSampleOnlineRule.check(importer.importClasses(OrderCouponEndpoint.class)))
                .doesNotThrowAnyException();
    }

    private static ArchRule loadDistributedTemplateCol09Rule(Path tempClassesDir) throws Exception {
        Path templateSource = resolveDistributedTemplateSource();
        JavaCompiler compiler =
                Objects.requireNonNull(ToolProvider.getSystemJavaCompiler(), "JDK JavaCompiler is required");
        StringWriter compilerOutput = new StringWriter();
        try (StandardJavaFileManager fileManager =
                compiler.getStandardFileManager(null, Locale.ROOT, StandardCharsets.UTF_8)) {
            Iterable<? extends JavaFileObject> units = fileManager.getJavaFileObjectsFromPaths(List.of(templateSource));
            List<String> options = List.of(
                    "--release",
                    "21",
                    "-encoding",
                    "UTF-8",
                    "-proc:none",
                    "-classpath",
                    System.getProperty("java.class.path"),
                    "-d",
                    tempClassesDir.toString());
            Boolean compiled = compiler.getTask(compilerOutput, fileManager, null, options, null, units)
                    .call();
            assertThat(compiled)
                    .withFailMessage("Failed to compile %s:%n%s", templateSource, compilerOutput)
                    .isTrue();
        }
        URL[] urls = {tempClassesDir.toUri().toURL()};
        try (URLClassLoader loader =
                new URLClassLoader(urls, LingxiaoArchitectureRuleScopeTest.class.getClassLoader())) {
            Class<?> templateClass = Class.forName("com.lingxiao.arch.LingxiaoArchitectureTest", true, loader);
            Field ruleField = templateClass.getDeclaredField("noParallelStreamInOnlineCode");
            ruleField.setAccessible(true);
            return (ArchRule) Objects.requireNonNull(ruleField.get(null));
        }
    }

    private static Path resolveDistributedTemplateSource() {
        Path fromModuleDir = Path.of("..", "configs", "archunit", "LingxiaoArchitectureTest.java");
        if (Files.isRegularFile(fromModuleDir)) {
            return fromModuleDir.normalize();
        }
        Path fromRepoRoot = Path.of("configs", "archunit", "LingxiaoArchitectureTest.java");
        if (Files.isRegularFile(fromRepoRoot)) {
            return fromRepoRoot;
        }
        throw new IllegalStateException(
                "Distributed template not found: configs/archunit/LingxiaoArchitectureTest.java");
    }
}
