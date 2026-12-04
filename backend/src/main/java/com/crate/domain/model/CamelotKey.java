package com.crate.domain.model;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Tom musical na notação Camelot (1A–12B), usada por DJs para mixagem harmônica.
 * A = menor, B = maior.
 */
public record CamelotKey(int number, Mode mode) {

    private static final Pattern NOTATION = Pattern.compile("^\\s*(1[0-2]|[1-9])\\s*([ABab])\\s*$");

    public enum Mode { MINOR, MAJOR }

    public CamelotKey {
        if (number < 1 || number > 12) {
            throw new IllegalArgumentException("Número Camelot precisa estar entre 1 e 12");
        }
        if (mode == null) {
            throw new IllegalArgumentException("Modo Camelot obrigatório");
        }
    }

    /** Lê "8A", "11b"... Devolve vazio para qualquer coisa que não seja Camelot válido. */
    public static Optional<CamelotKey> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        var matcher = NOTATION.matcher(raw);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        var mode = matcher.group(2).toUpperCase(Locale.ROOT).equals("A") ? Mode.MINOR : Mode.MAJOR;
        return Optional.of(new CamelotKey(Integer.parseInt(matcher.group(1)), mode));
    }

    public String notation() {
        return number + (mode == Mode.MINOR ? "A" : "B");
    }

    /** Distância na roda (0–6), ignorando o modo. */
    public int wheelDistance(CamelotKey other) {
        int diff = Math.abs(number - other.number);
        return Math.min(diff, 12 - diff);
    }

    /** Regra clássica: mesmo tom, vizinho na roda ou relativo maior/menor. */
    public boolean isHarmonicWith(CamelotKey other) {
        int distance = wheelDistance(other);
        return (mode == other.mode && distance <= 1) || (distance == 0);
    }

    @Override
    public String toString() {
        return notation();
    }
}
