package com.crate.domain.model;

import com.crate.domain.exception.InvalidBriefException;
import java.util.List;

/**
 * Curva de energia desenhada pelo DJ: pontos igualmente espaçados ao longo do set,
 * interpolados linearmente.
 */
public record EnergyCurve(List<Double> points) {

    public static final int MIN_POINTS = 2;
    public static final int MAX_POINTS = 12;

    public EnergyCurve {
        if (points == null || points.size() < MIN_POINTS || points.size() > MAX_POINTS) {
            throw new InvalidBriefException("A curva precisa de %d a %d pontos".formatted(MIN_POINTS, MAX_POINTS));
        }
        for (Double point : points) {
            if (point == null || point < 1 || point > 10) {
                throw new InvalidBriefException("Cada ponto da curva precisa estar entre 1 e 10");
            }
        }
        points = List.copyOf(points);
    }

    /** Energia esperada numa posição do set, de 0.0 (início) a 1.0 (fim). */
    public Energy energyAt(double position) {
        double clamped = Math.max(0, Math.min(1, position));
        int segments = points.size() - 1;
        double x = clamped * segments;
        int index = Math.min((int) Math.floor(x), segments - 1);
        double fraction = x - index;
        double value = points.get(index) + (points.get(index + 1) - points.get(index)) * fraction;
        return new Energy(value);
    }
}
