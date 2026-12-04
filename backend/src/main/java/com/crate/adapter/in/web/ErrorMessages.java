package com.crate.adapter.in.web;

import com.crate.adapter.in.web.dto.ErrorDto;
import com.crate.application.port.out.DiscoveryFailedException;

/** Mensagens para o DJ, em português, a partir do motivo da falha. */
final class ErrorMessages {

    private ErrorMessages() {
    }

    static ErrorDto of(DiscoveryFailedException e) {
        var message = switch (e.reason()) {
            case NOT_CONFIGURED -> "Falta a chave da API: defina ANTHROPIC_API_KEY no backend (veja o README).";
            case UNAUTHORIZED -> "A chave da API foi recusada. Confira o ANTHROPIC_API_KEY e se a busca na web está liberada.";
            case RATE_LIMITED -> "Limite de uso da API atingido. Espere um pouco e tente de novo.";
            case REFUSED -> "O Claude recusou esse pedido. Tente reformular o briefing.";
            case INVALID_RESPONSE -> "A resposta veio num formato inesperado. Tente de novo.";
            case UNAVAILABLE -> "Não consegui falar com o Claude agora. Tente de novo em instantes.";
        };
        return new ErrorDto(e.reason().name(), message);
    }
}
