package com.lingxiao.guidelines.compliant;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

final class SpotlessWildcardImportSuppressionFixture {

    void exerciseAllowedImports() {
        Runnable action = mock(Runnable.class);
        action.run();
        verify(action).run();
        assertThat(action).isNotNull();
        assertTrue(action != null);
    }
}
