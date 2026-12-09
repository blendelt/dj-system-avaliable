package com.crate.domain.model;

import com.crate.domain.exception.InvalidReferenceException;
import java.util.Locale;
import java.util.Objects;

/**
 * Um artista ou uma faixa guardada para reusar em sets futuros, sem digitar de novo.
 * O texto fica como o DJ escreveu (espaços extras saem); {@link #key()} ignora maiúsculas,
 * então "Âme" e "âme" são a mesma referência.
 */
public record SavedReference(ReferenceKind kind, String value) {

    /** Quantas referências (artistas e faixas somados) cada pessoa pode guardar. */
    public static final int MAX_PER_USER = 300;

    public SavedReference {
        Objects.requireNonNull(kind, "kind");
        value = value == null ? "" : value.strip().replaceAll("\\s+", " ");
        if (value.isEmpty()) {
            throw new InvalidReferenceException("Referência vazia");
        }
        if (value.length() > kind.maxLength()) {
            throw new InvalidReferenceException(
                    "Referência longa demais (máximo " + kind.maxLength() + " caracteres): " + value.substring(0, 40) + "…");
        }
    }

    /** Chave sem diferença de maiúsculas, para não guardar a mesma referência duas vezes. */
    public String key() {
        return keyOf(value);
    }

    public static String keyOf(String value) {
        return value == null ? "" : value.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
