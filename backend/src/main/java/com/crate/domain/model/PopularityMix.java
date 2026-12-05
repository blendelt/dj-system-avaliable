package com.crate.domain.model;

import com.crate.domain.exception.InvalidBriefException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;

/**
 * Proporção de faixas conhecidas, medianas e raras no set. Os números são pesos (podem ser
 * porcentagens ou quantidades); {@link #distribute(int)} transforma em quantidades que fecham
 * exatamente no total de faixas.
 */
public record PopularityMix(int known, int middle, int rare) {

    public static final PopularityMix BALANCED = new PopularityMix(30, 40, 30);
    private static final int MAX_WEIGHT = 100;

    public PopularityMix {
        for (int weight : new int[] {known, middle, rare}) {
            if (weight < 0 || weight > MAX_WEIGHT) {
                throw new InvalidBriefException("Cada parte do mix de popularidade vai de 0 a " + MAX_WEIGHT);
            }
        }
        if (known + middle + rare == 0) {
            throw new InvalidBriefException("O mix de popularidade precisa de pelo menos uma faixa");
        }
    }

    public int weightOf(Popularity popularity) {
        return switch (popularity) {
            case KNOWN -> known;
            case MIDDLE -> middle;
            case RARE -> rare;
        };
    }

    /**
     * Quantas faixas de cada tipo, somando exatamente {@code trackCount}. Método do maior resto:
     * cada tipo recebe a parte inteira e as sobras vão para as maiores frações (empate: conhecidas,
     * medianas, raras). O frontend usa a mesma regra para mostrar os números.
     */
    public Map<Popularity, Integer> distribute(int trackCount) {
        if (trackCount < 0) {
            throw new IllegalArgumentException("trackCount negativo");
        }
        int total = known + middle + rare;
        var counts = new EnumMap<Popularity, Integer>(Popularity.class);
        int assigned = 0;
        for (var popularity : Popularity.values()) {
            int share = weightOf(popularity) * trackCount / total;
            counts.put(popularity, share);
            assigned += share;
        }
        var byRemainder = Arrays.stream(Popularity.values())
                .sorted(Comparator.comparingInt((Popularity p) -> -(weightOf(p) * trackCount % total))
                        .thenComparingInt(Enum::ordinal))
                .toList();
        for (int i = 0; assigned < trackCount; i++, assigned++) {
            counts.merge(byRemainder.get(i % byRemainder.size()), 1, Integer::sum);
        }
        return counts;
    }
}
