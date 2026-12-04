package com.crate.adapter.in.web.dto;

/** Erro enviado por SSE: código estável para o frontend + mensagem em português. */
public record ErrorDto(String code, String message) {
}
