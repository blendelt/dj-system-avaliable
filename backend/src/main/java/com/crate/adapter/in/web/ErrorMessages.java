package com.crate.adapter.in.web;

import com.crate.adapter.in.web.dto.ErrorDto;
import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.quota.QuotaExceededException;

/** Mensagens para o DJ, em português, a partir do motivo da falha. */
final class ErrorMessages {

    private ErrorMessages() {
    }

    static ErrorDto of(DiscoveryFailedException e) {
        var message = switch (e.reason()) {
            case NOT_CONFIGURED -> "Não achei um Claude para usar. Faça login no Claude Code nesta máquina (comando claude) "
                    + "e rode o backend fora do Docker em modo local, ou defina ANTHROPIC_API_KEY (veja o README).";
            case UNAUTHORIZED -> "O acesso ao Claude foi recusado. Confira o ANTHROPIC_API_KEY (ou o login do Claude Code) e se a busca na web está liberada.";
            case RATE_LIMITED -> "Limite de uso do Claude atingido (da API ou da sua assinatura). Espere um pouco e tente de novo.";
            case REFUSED -> "O Claude recusou esse pedido. Tente reformular o briefing.";
            case INVALID_RESPONSE -> "A resposta veio num formato inesperado. Tente de novo.";
            case UNAVAILABLE -> "Não consegui falar com o Claude agora. Tente de novo em instantes.";
        };
        return new ErrorDto(e.reason().name(), message);
    }

    static ErrorDto of(QuotaExceededException e) {
        if (e.limit() == 0) {
            return new ErrorDto("QUOTA_EXCEEDED", "Esse recurso está desligado nesta instalação do Crate.");
        }
        var what = switch (e.kind()) {
            case CRATE -> e.limit() == 1 ? "o crate de hoje" : "os " + e.limit() + " crates de hoje";
            case REPLACEMENT -> e.limit() == 1 ? "a troca de faixa de hoje" : "as " + e.limit() + " trocas de faixa de hoje";
        };
        return new ErrorDto("QUOTA_EXCEEDED", "Você já usou " + what + ". A cota renova à meia-noite.");
    }
}
