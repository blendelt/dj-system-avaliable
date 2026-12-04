package com.crate.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Sobe a aplicação inteira, sem chave e sem motor de set, e confere a API. */
@SpringBootTest(properties = {"crate.claude.api-key=", "crate.sequencer.base-url=http://127.0.0.1:9", "crate.sequencer.timeout=1s"})
@AutoConfigureMockMvc
class CrateApiIntegrationTest {

    private static final String BRIEF = """
            {"mood":"galpão às 4h","genres":["Techno"],"referenceArtists":[],"referenceTracks":[],
             "durationMinutes":60,"bpmMin":128,"bpmMax":134,"discovery":"UNDERGROUND","curve":[5,8,9]}""";

    @Autowired
    MockMvc mvc;

    @Test
    void rejectsInvalidBrief() throws Exception {
        mvc.perform(post("/api/crates").contentType(MediaType.APPLICATION_JSON)
                        .content(BRIEF.replace("\"durationMinutes\":60", "\"durationMinutes\":5")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void flowIsUnavailableWhenSequencerIsDown() throws Exception {
        var body = """
                {"brief":%s,"tracks":[
                  {"artist":"A","title":"Um","bpm":130,"key":"5A","energy":6,"verified":false},
                  {"artist":"B","title":"Dois","bpm":131,"key":"6A","energy":8,"verified":false}]}""".formatted(BRIEF);

        mvc.perform(post("/api/crates/flow").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }
}
