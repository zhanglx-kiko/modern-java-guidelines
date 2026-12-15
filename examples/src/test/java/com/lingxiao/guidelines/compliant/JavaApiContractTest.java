package com.lingxiao.guidelines.compliant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class JavaApiContractTest {

    @Test
    void shouldDistinguishMapImplementationsWhenTheLookupKeyHasTheWrongType() {
        Map<Long, String> hash = new HashMap<>(Map.of(1L, "order"));
        Map<Long, String> sorted = new TreeMap<>(hash);
        Object wrongKey = Integer.valueOf(1);
        assertThat(hash.get(wrongKey)).isNull();
        assertThatThrownBy(() -> sorted.get(wrongKey)).isInstanceOf(ClassCastException.class);
    }

    @Test
    void shouldDistinguishExactRescalingFromTextualScaleLimits() {
        BigDecimal value = new BigDecimal("1.230");
        assertThat(value.scale()).isEqualTo(3);
        assertThat(value.setScale(2, RoundingMode.UNNECESSARY)).isEqualTo(new BigDecimal("1.23"));
        assertThatThrownBy(() -> new BigDecimal("1.231").setScale(2, RoundingMode.UNNECESSARY))
                .isInstanceOf(ArithmeticException.class);
        BigDecimal integer = new BigDecimal("1000.00");
        BigDecimal stripped = integer.stripTrailingZeros();
        assertThat(stripped.scale()).isNegative();
        assertThat(stripped.compareTo(integer)).isZero();
        assertThat(stripped.equals(integer)).isFalse();
    }

    @Test
    void shouldUseTheRequestedLanguageForEnglishDateNames() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM EEEE", Locale.ENGLISH);
        assertThat(formatter.format(LocalDate.of(2026, 12, 14))).isEqualTo("December Monday");
    }

    @Test
    void shouldAllowReplacementButRejectSizeChangesOnAnArrayView() {
        String[] names = {"one"};
        List<String> view = Arrays.asList(names);
        view.set(0, "two");
        assertThat(names).containsExactly("two");
        assertThat(view.remove("one")).isFalse();
        assertThatThrownBy(() -> view.remove("two")).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> view.add("three")).isInstanceOf(UnsupportedOperationException.class);
    }
}
