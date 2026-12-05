package com.crate.adapter.in.web.dto;

/** Playlist salva. Datas em milissegundos desde 1970 (UTC). */
public record PlaylistDto(String id, String name, long createdAt, long updatedAt, BriefRequest brief, CrateDto crate) {
}
