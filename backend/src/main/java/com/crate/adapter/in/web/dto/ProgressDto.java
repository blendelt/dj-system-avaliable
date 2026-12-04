package com.crate.adapter.in.web.dto;

/** Evento de progresso enviado por SSE. Só os campos do tipo vêm preenchidos. */
public record ProgressDto(String type, String query, String host, Integer count) {
}
