package com.crate.adapter.in.web.auth;

import java.util.List;
import java.util.Objects;

/** Como se entra no Crate: modo ({@code oauth} ou {@code local}) e provedores disponíveis. */
public record LoginOptions(String mode, List<String> providers) {

    public LoginOptions {
        Objects.requireNonNull(mode, "mode");
        providers = providers == null ? List.of() : List.copyOf(providers);
    }
}
