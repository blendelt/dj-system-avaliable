package com.crate.adapter.in.web.dto;

import java.util.List;

/** Resposta de GET /api/me: sempre 200, com {@code authenticated=false} para visitantes. */
public record AccountDto(
        boolean authenticated,
        String mode,
        List<String> providers,
        UserDto user,
        List<AllowanceDto> usage) {

    public record UserDto(String name, String avatarUrl, String provider) {
    }

    /** {@code limit} e {@code remaining} vêm nulos quando não há limite. */
    public record AllowanceDto(String kind, int used, Integer limit, Integer remaining) {
    }
}
