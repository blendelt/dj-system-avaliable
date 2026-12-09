package com.crate.adapter.in.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** API da biblioteca de referências com a aplicação inteira e banco em memória. */
@SpringBootTest(properties = {
        "crate.claude.api-key=",
        "crate.sequencer.base-url=http://127.0.0.1:9",
        "crate.auth.mode=oauth",
        "spring.datasource.url=jdbc:h2:mem:crate-references;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class ReferenceApiIntegrationTest {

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

    private ResultActions change(String subject, String path, String body) throws Exception {
        return mvc.perform(post(path).with(as(subject)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void fullCycle() throws Exception {
        mvc.perform(get("/api/references").with(as("501")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artists.length()").value(0))
                .andExpect(jsonPath("$.tracks.length()").value(0));

        change("501", "/api/references", "{\"kind\":\"artist\",\"values\":[\"Mind Against\",\"Âme\",\"mind against\"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artists.length()").value(2))
                .andExpect(jsonPath("$.artists[0]").value("Mind Against"))
                .andExpect(jsonPath("$.artists[1]").value("Âme"));
        change("501", "/api/references", "{\"kind\":\"track\",\"values\":[\"Tale Of Us – Nova\"]}")
                .andExpect(jsonPath("$.tracks[0]").value("Tale Of Us – Nova"))
                .andExpect(jsonPath("$.artists.length()").value(2));

        change("501", "/api/references/remove", "{\"kind\":\"artist\",\"values\":[\"MIND AGAINST\"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artists.length()").value(1))
                .andExpect(jsonPath("$.artists[0]").value("Âme"));

        mvc.perform(get("/api/references").with(as("501")))
                .andExpect(jsonPath("$.artists[0]").value("Âme"))
                .andExpect(jsonPath("$.tracks[0]").value("Tale Of Us – Nova"));
    }

    @Test
    void eachUserHasTheirOwnLibrary() throws Exception {
        change("601", "/api/references", "{\"kind\":\"artist\",\"values\":[\"Barac\"]}").andExpect(status().isOk());

        change("602", "/api/references/remove", "{\"kind\":\"artist\",\"values\":[\"Barac\"]}")
                .andExpect(jsonPath("$.artists.length()").value(0));
        mvc.perform(get("/api/references").with(as("601"))).andExpect(jsonPath("$.artists[0]").value("Barac"));
    }

    @Test
    void visitorsMissingCsrfAndInvalidInputAreRejected() throws Exception {
        mvc.perform(get("/api/references")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/references").with(as("701"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"kind\":\"artist\",\"values\":[\"Âme\"]}"))
                .andExpect(status().isForbidden());

        change("701", "/api/references", "{\"kind\":\"label\",\"values\":[\"Innervisions\"]}").andExpect(status().isBadRequest());
        change("701", "/api/references", "{\"kind\":\"artist\",\"values\":[]}").andExpect(status().isBadRequest());
        change("701", "/api/references", "{\"kind\":\"artist\",\"values\":[\"%s\"]}".formatted("x".repeat(121)))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/references").with(as("701"))).andExpect(jsonPath("$.artists.length()").value(0));
    }
}
