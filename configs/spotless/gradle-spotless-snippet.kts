// 现代 Java 开发手册（凌霄版）v2.4.6 · Gradle Kotlin DSL Spotless 配置片段
// 适用于 [FMT-01] 至 [FMT-04] 和 [GATE-01]。运行 ./gradlew check 会执行格式检查。
//
// plugins {
//     id("com.diffplug.spotless") version "8.1.0"
// }

spotless {
    // PR 专用增量检查可取消注释。main push 不能只依赖该基线，必须另跑一次全量检查。
    // ratchetFrom("origin/main")

    java {
        target("src/main/java/**/*.java")
        palantirJavaFormat("2.103.0").style("PALANTIR")
        removeUnusedImports()
        forbidWildcardImports()
        // [JDK 25] 目标字节码为 25 时取消下面注释，禁止 import module ...;
        // forbidModuleImports()
    }

    format("javaTest", com.diffplug.gradle.spotless.JavaExtension::class.java) {
        target("src/test/java/**/*.java")
        palantirJavaFormat("2.103.0").style("PALANTIR")
        removeUnusedImports()
        forbidWildcardImports()
        listOf(
            "import static org.junit.jupiter.api.Assertions.*;",
            "import static org.assertj.core.api.Assertions.*;",
            "import static org.mockito.Mockito.*;",
        ).forEach { allowedImport ->
            suppressLintsFor {
                path = "*"
                step = "forbidWildcardImports"
                shortCode = allowedImport
            }
        }
    }
}
