package com.crate.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.domain.exception.InvalidBriefException;
import com.crate.domain.model.Popularity;
import com.crate.domain.model.PopularityMix;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PopularityMixTest {

    @Test
    void countsUsedAsWeightsComeBackExactly() {
        assertThat(new PopularityMix(3, 5, 4).distribute(12))
                .isEqualTo(Map.of(Popularity.KNOWN, 3, Popularity.MIDDLE, 5, Popularity.RARE, 4));
    }

    @Test
    void leftoversGoToTheLargestFractions() {
        // 30/40/30 de 12 = 3,6 / 4,8 / 3,6 → 3/4/3 e sobram 2: medianas (0,8) e depois conhecidas (empate de 0,6).
        assertThat(PopularityMix.BALANCED.distribute(12))
                .isEqualTo(Map.of(Popularity.KNOWN, 4, Popularity.MIDDLE, 5, Popularity.RARE, 3));
        // 0/20/80 de 12 = 0 / 2,4 / 9,6 → a sobra vai para as raras.
        assertThat(new PopularityMix(0, 20, 80).distribute(12))
                .isEqualTo(Map.of(Popularity.KNOWN, 0, Popularity.MIDDLE, 2, Popularity.RARE, 10));
    }

    @ParameterizedTest
    @CsvSource({"60,30,10", "30,40,30", "10,30,60", "0,20,80", "1,1,1", "0,0,7"})
    void alwaysAddsUpToTheTrackCount(int known, int middle, int rare) {
        var mix = new PopularityMix(known, middle, rare);
        for (int tracks = 0; tracks <= 24; tracks++) {
            int sum = mix.distribute(tracks).values().stream().mapToInt(Integer::intValue).sum();
            assertThat(sum).as("%d faixas", tracks).isEqualTo(tracks);
        }
    }

    @Test
    void rejectsEmptyOrOutOfRangeMix() {
        assertThatThrownBy(() -> new PopularityMix(0, 0, 0)).isInstanceOf(InvalidBriefException.class);
        assertThatThrownBy(() -> new PopularityMix(-1, 50, 50)).isInstanceOf(InvalidBriefException.class);
        assertThatThrownBy(() -> new PopularityMix(101, 0, 0)).isInstanceOf(InvalidBriefException.class);
    }
}
