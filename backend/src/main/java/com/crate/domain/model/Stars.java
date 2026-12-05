package com.crate.domain.model;

import com.crate.domain.exception.InvalidTrackException;

/**
 * Energia e momento do set, de 1 a 4 estrelas: 1 abertura/warmup, 2 warmup mais movimentado,
 * 3 pista com groove intenso, 4 energia alta (meio-final e final). Vale a sensação, não só o BPM.
 */
public record Stars(int value) {

    public static final int MIN = 1;
    public static final int MAX = 4;

    public Stars {
        if (value < MIN || value > MAX) {
            throw new InvalidTrackException("Estrelas vão de 1 a 4");
        }
    }

    /** Estrelas esperadas para a energia que a curva pede num slot (0–10). */
    public static Stars forEnergy(Energy energy) {
        double e = energy.value();
        return new Stars(e < 4 ? 1 : e < 6 ? 2 : e < 8 ? 3 : 4);
    }
}
