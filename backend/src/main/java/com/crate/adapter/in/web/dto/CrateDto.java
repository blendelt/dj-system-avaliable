package com.crate.adapter.in.web.dto;

import java.util.List;

/** Crate pronto, como o frontend recebe. */
public record CrateDto(String title, String summary, List<TrackDto> tracks, FlowDto flow) {
}
