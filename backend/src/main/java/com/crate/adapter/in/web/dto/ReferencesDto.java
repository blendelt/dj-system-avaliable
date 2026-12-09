package com.crate.adapter.in.web.dto;

import java.util.List;

/** A biblioteca de referências do usuário, separada em artistas e faixas, em ordem alfabética. */
public record ReferencesDto(List<String> artists, List<String> tracks) {
}
