package com.crate.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.crate.domain.model.CamelotKey;
import com.crate.domain.model.CamelotKey.Mode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CamelotKeyTest {

    @Test
    void parsesValidNotation() {
        assertThat(CamelotKey.parse(" 8a ")).contains(new CamelotKey(8, Mode.MINOR));
        assertThat(CamelotKey.parse("12B")).contains(new CamelotKey(12, Mode.MAJOR));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "13A", "0B", "8C", "A8", "Am", "8"})
    void rejectsAnythingElse(String raw) {
        assertThat(CamelotKey.parse(raw)).isEmpty();
    }

    @Test
    void wheelWrapsAround() {
        var twelve = new CamelotKey(12, Mode.MINOR);
        var one = new CamelotKey(1, Mode.MINOR);
        assertThat(twelve.wheelDistance(one)).isEqualTo(1);
        assertThat(twelve.isHarmonicWith(one)).isTrue();
    }

    @Test
    void relativeMajorMinorIsHarmonic() {
        assertThat(new CamelotKey(8, Mode.MINOR).isHarmonicWith(new CamelotKey(8, Mode.MAJOR))).isTrue();
        assertThat(new CamelotKey(8, Mode.MINOR).isHarmonicWith(new CamelotKey(9, Mode.MAJOR))).isFalse();
        assertThat(new CamelotKey(8, Mode.MINOR).isHarmonicWith(new CamelotKey(3, Mode.MINOR))).isFalse();
    }
}
