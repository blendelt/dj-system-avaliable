package com.crate.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Sobe a aplicação inteira, sem chave, sem motor de set e com banco em memória, e confere a API e a segurança. */
@SpringBootTest(properties = {
        "crate.claude.api-key=",
        "crate.sequencer.base-url=http://127.0.0.1:9",
        "crate.sequencer.timeout=1s",
        "crate.auth.mode=oauth",
        "crate.quota.crates-per-day=0",
        "spring.datasource.url=jdbc:h2:mem:crate-api;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class CrateApiIntegrationTest {

    static final String BRIEF = """
            {"mood":"galpão às 4h","genres":["Techno"],"referenceArtists":[],"referenceTracks":[],
             "durationMinutes":60,"bpmMin":128,"bpmMax":134,"popularity":{"known":10,"middle":30,"rare":60},"curve":[5,8,9]}""";

    @Autowired
    MockMvc mvc;

    private static RequestPostProcessor signedIn() {
        return oauth2Login()
                .clientRegistration(ClientRegistration
                        .withRegistrationId("github")
                        .clientId("id").clientSecret("secret")
                        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                        .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                        .authorizationUri("https://github.com/login/oauth/authorize")
                        .tokenUri("https://github.com/login/oauth/access_token")
                        .build())
                .attributes(attributes -> {
                    attributes.put("sub", "42");
                    attributes.put("name", "Ana DJ");
                    attributes.put("avatar_url", "https://avatars.example/ana.png");
                });
    }

    @Test
    void visitorSeesHowToSignIn() throws Exception {
        mvc.perform(get("/api/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.mode").value("oauth"))
                .andExpect(jsonPath("$.providers").isEmpty());
    }

    @Test
    void visitorCannotGenerate() throws Exception {
        mvc.perform(post("/api/crates").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(BRIEF))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void postsWithoutCsrfTokenAreRejected() throws Exception {
        mvc.perform(post("/api/crates").with(signedIn()).contentType(MediaType.APPLICATION_JSON).content(BRIEF))
                .andExpect(status().isForbidden());
    }

    @Test
    void signedInUserSeesNameAndQuota() throws Exception {
        mvc.perform(get("/api/me").with(signedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.user.name").value("Ana DJ"))
                .andExpect(jsonPath("$.user.provider").value("github"))
                .andExpect(jsonPath("$.user.avatarUrl").value("https://avatars.example/ana.png"))
                .andExpect(jsonPath("$.usage[0].kind").value("crate"))
                .andExpect(jsonPath("$.usage[0].limit").value(0))
                .andExpect(jsonPath("$.usage[1].kind").value("replacement"))
                .andExpect(jsonPath("$.usage[1].limit").value(20));
    }

    @Test
    void rejectsInvalidBrief() throws Exception {
        mvc.perform(post("/api/crates").with(signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(BRIEF.replace("\"durationMinutes\":60", "\"durationMinutes\":5")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void exhaustedQuotaComesBackAsAStreamError() throws Exception {
        var result = mvc.perform(post("/api/crates").with(signedIn()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(BRIEF))
                .andExpect(request().asyncStarted())
                .andReturn();
        result.getAsyncResult(5_000);

        assertThat(result.getResponse().getContentAsString())
                .contains("event:error")
                .contains("QUOTA_EXCEEDED");
    }

    @Test
    void flowIsUnavailableWhenSequencerIsDown() throws Exception {
        var body = """
                {"brief":%s,"tracks":[
                  {"artist":"A","title":"Um","bpm":130,"key":"5A","energy":6,"verified":false},
                  {"artist":"B","title":"Dois","bpm":131,"key":"6A","energy":8,"verified":false}]}""".formatted(BRIEF);

        mvc.perform(post("/api/crates/flow").with(signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void logoutAnswersNoContent() throws Exception {
        mvc.perform(post("/api/logout").with(signedIn()).with(csrf()))
                .andExpect(status().isNoContent());
    }
}
