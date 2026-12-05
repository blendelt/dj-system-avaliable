package com.crate.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** Modo local (desenvolvimento): sem login, todo pedido é o mesmo usuário. */
@SpringBootTest(properties = {
        "crate.auth.mode=local",
        "spring.datasource.url=jdbc:h2:mem:crate-local;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class LocalModeIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void everyoneIsTheLocalUser() throws Exception {
        mvc.perform(get("/api/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.mode").value("local"))
                .andExpect(jsonPath("$.user.name").value("DJ local"))
                .andExpect(jsonPath("$.usage[0].kind").value("crate"))
                .andExpect(jsonPath("$.usage[0].limit").doesNotExist())
                .andExpect(jsonPath("$.usage[0].remaining").doesNotExist());
    }
}
