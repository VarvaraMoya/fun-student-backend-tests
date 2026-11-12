package com.example.student.controller;

import com.example.student.support.IntegrationTestSupport;
import org.junit.jupiter.api.Test;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserControllerTest extends IntegrationTestSupport {
    private static final String USERS = "/api/v1/users";

    @Test
    void superAdminListsUsersWithoutPasswords() throws Exception {
        mvc.perform(get(USERS).header("Authorization", bearer("superadmin@example.com", "superAdmin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responses[0].email").isString())
                .andExpect(jsonPath("$.responses[*].password").isEmpty());
    }

    @Test
    void superAdminCreatesUpdatesAndDeletesAccount() throws Exception {
        String admin = bearer("superadmin@example.com", "superAdmin");
        String response = mvc.perform(post(USERS + "/save").header("Authorization", admin)
                        .contentType(APPLICATION_JSON).content("""
                        {"email":"new@example.com","password":"example-password","roles":["TEACHER"]}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.roles[0]").value("TEACHER"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(response).get("id").asLong();
        login("new@example.com", "example-password")
                .andExpect(status().isOk()).andExpect(jsonPath("$.roles[0]").value("ROLE_TEACHER"));
        mvc.perform(put(USERS + "/{id}", id).header("Authorization", admin)
                        .contentType(APPLICATION_JSON).content("""
                        {"email":"new@example.com","roles":["ADMIN"]}
                        """))
                .andExpect(status().isOk());
        login("new@example.com", "example-password")
                .andExpect(status().isOk()).andExpect(jsonPath("$.roles[0]").value("ROLE_ADMIN"));
        mvc.perform(delete(USERS + "/{id}", id).header("Authorization", admin))
                .andExpect(status().isOk());
        login("new@example.com", "example-password").andExpect(status().isForbidden());
    }

    @Test
    void rejectsUnknownRoleInBody() throws Exception {
        mvc.perform(post(USERS + "/save").header("Authorization", bearer("superadmin@example.com", "superAdmin"))
                        .contentType(APPLICATION_JSON).content("""
                        {"email":"new@example.com","password":"example-password","roles":["UNKNOWN"]}
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deniesUserManagementToAdmin() throws Exception {
        String admin = bearer("admin@example.com", "admin");
        mvc.perform(get(USERS).header("Authorization", admin)).andExpect(status().isForbidden());
        mvc.perform(delete(USERS + "/1").header("Authorization", admin)).andExpect(status().isForbidden());
    }
}
