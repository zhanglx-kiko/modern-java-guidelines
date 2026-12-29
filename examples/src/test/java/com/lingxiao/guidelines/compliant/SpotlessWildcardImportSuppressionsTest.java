package com.lingxiao.guidelines.compliant;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class SpotlessWildcardImportSuppressionsTest {

    @Test
    void shouldAllowOnlyTheDocumentedStaticImportExceptions() throws IOException {
        Path source = Path.of("src/test/resources/wildcard-imports/SpotlessWildcardImportSuppressionFixture.java");
        Pattern wildcardImport = Pattern.compile("(?m)^import static ([\\w.]+)\\.\\*;$");
        var matcher = wildcardImport.matcher(Files.readString(source));
        var imports = new ArrayList<String>();
        while (matcher.find()) {
            imports.add(matcher.group(1));
        }

        assertThat(imports)
                .containsExactlyInAnyOrder(
                        "org.assertj.core.api.Assertions", "org.junit.jupiter.api.Assertions", "org.mockito.Mockito");
        assertTrue(imports.size() == 3);
    }
}
