package com.example.student.controller;

import com.example.student.support.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthControllerTest extends IntegrationTestSupport {
    @Test
    void returnsTokenAndRoleForValidCredentials() throws Exception {
        login("admin@example.com", "admin")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_ADMIN"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"email\":\"incorrect\",\"password\":\"admin\"}",
            "{\"email\":\" \",\"password\":\"admin\"}",
            "{\"password\":\"admin\"}",
            "{\"email\":\"admin@example.com\",\"password\":\" \"}",
            "{\"email\":\"admin@example.com\"}",
            "{"
    })
    void rejectsInvalidLoginBody(String body) throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsWrongPassword() throws Exception {
        login("admin@example.com", "wrong-password").andExpect(status().isForbidden());
    }

    @Test
    void rejectsUnknownAccount() throws Exception {
        login("missing@example.com", "admin").andExpect(status().isForbidden());
    }

    @Test
    void rejectsMalformedBearerToken() throws Exception {
        mvc.perform(get("/api/v1/student").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }
}
