package com.crate.adapter.in.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** API de playlists com a aplicação inteira e banco em memória: fluxo completo, isolamento entre usuários e validação. */
@SpringBootTest(properties = {
        "crate.claude.api-key=",
        "crate.sequencer.base-url=http://127.0.0.1:9",
        "crate.auth.mode=oauth",
        "spring.datasource.url=jdbc:h2:mem:crate-playlists;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class PlaylistApiIntegrationTest {

    private static final String CRATE = """
            {"title":"Galpão 4AM","summary":"hipnótico","tracks":[
              {"artist":"Âme","title":"Rej","label":"Innervisions","bpm":122,"key":"8A","energy":5,
               "source":"https://www.beatport.com/track/rej/1","verified":true,"popularity":"known"},
              {"artist":"Barac","title":"Hypnotic Grayscale","bpm":124,"verified":false,"popularity":"rare"}],
             "flow":{"available":true,"score":81,"transitions":[
              {"fromPosition":1,"toPosition":2,"harmonicCost":0.1,"bpmCost":0.2,"energyCost":0.3,"quality":"smooth"}]}}""";

    private static final String CREATE = """
            {"name":"Minha playlist","brief":%s,"crate":%s}""".formatted(CrateApiIntegrationTest.BRIEF, CRATE);

    @Autowired
    MockMvc mvc;

    private static RequestPostProcessor as(String subject) {
        return oauth2Login()
                .clientRegistration(ClientRegistration.withRegistrationId("github")
                        .clientId("id").clientSecret("secret")
                        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                        .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                        .authorizationUri("https://github.com/login/oauth/authorize")
                        .tokenUri("https://github.com/login/oauth/access_token")
                        .build())
                .attributes(attributes -> {
                    attributes.put("sub", subject);
                    attributes.put("name", "DJ " + subject);
                });
    }

    private String create(String subject) throws Exception {
        var body = mvc.perform(post("/api/playlists").with(as(subject)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(CREATE))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void fullCycle() throws Exception {
        var id = create("101");

        mvc.perform(get("/api/playlists").with(as("101")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Minha playlist"))
                .andExpect(jsonPath("$[0].brief.durationMinutes").value(60))
                .andExpect(jsonPath("$[0].crate.tracks[0].key").value("8A"))
                .andExpect(jsonPath("$[0].crate.tracks[1].popularity").value("rare"))
                .andExpect(jsonPath("$[0].crate.flow.transitions[0].quality").value("smooth"));

        mvc.perform(patch("/api/playlists/" + id).with(as("101")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Galpão, versão 2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Galpão, versão 2"))
                .andExpect(jsonPath("$.crate.tracks.length()").value(2));

        mvc.perform(delete("/api/playlists/" + id).with(as("101")).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/playlists/" + id).with(as("101")))
                .andExpect(status().isNotFound());
    }

    @Test
    void someoneElsesPlaylistLooksLikeItDoesNotExist() throws Exception {
        var id = create("201");

        mvc.perform(get("/api/playlists").with(as("202"))).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/playlists/" + id).with(as("202"))).andExpect(status().isNotFound());
        mvc.perform(patch("/api/playlists/" + id).with(as("202")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"minha agora\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/playlists/" + id).with(as("202")).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(get("/api/playlists/" + id).with(as("201"))).andExpect(jsonPath("$.name").value("Minha playlist"));
    }

    @Test
    void visitorsAndMissingCsrfAreRejected() throws Exception {
        mvc.perform(get("/api/playlists")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/playlists").with(as("301"))
                        .contentType(MediaType.APPLICATION_JSON).content(CREATE))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidInputIsBadRequestAndUnknownIdIsNotFound() throws Exception {
        var noTracks = """
                {"brief":%s,"crate":{"title":"vazio","summary":"","tracks":[],"flow":null}}""".formatted(CrateApiIntegrationTest.BRIEF);
        mvc.perform(post("/api/playlists").with(as("401")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(noTracks))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/playlists").with(as("401")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(CREATE.replace("Minha playlist", "x".repeat(121))))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/playlists/nao-existe").with(as("401"))).andExpect(status().isNotFound());
    }
}
