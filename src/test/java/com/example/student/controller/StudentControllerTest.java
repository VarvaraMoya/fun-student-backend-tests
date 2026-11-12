package com.example.student.controller;

import com.example.student.support.IntegrationTestSupport;
import org.junit.jupiter.api.Test;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StudentControllerTest extends IntegrationTestSupport {
    private static final String STUDENTS = "/api/v1/student";
    private static final String NEW_STUDENT = """
            {"name":"Anna","surname":"Test","phone_number":"+79991234567","email":"anna@example.com"}
            """;

    @Test
    void teacherReadsListAndBothDetailRoutes() throws Exception {
        String teacher = bearer("teacher@example.com", "teacher");
        String response = mvc.perform(get(STUDENTS).header("Authorization", teacher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").isNumber())
                .andExpect(jsonPath("$.response[0].id").isNumber())
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(response).get("response").get(0).get("id").asLong();
        mvc.perform(get(STUDENTS + "/{id}", id).header("Authorization", teacher))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mvc.perform(get(STUDENTS + "/info/{id}", id).header("Authorization", teacher))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
    }

    @Test
    void adminCreatesUpdatesAndDeletesStudent() throws Exception {
        String admin = bearer("admin@example.com", "admin");
        String response = mvc.perform(post(STUDENTS + "/save").header("Authorization", admin)
                        .contentType(APPLICATION_JSON).content(NEW_STUDENT))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Anna"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(response).get("id").asLong();

        mvc.perform(get(STUDENTS + "/{id}", id).header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value("+79991234567"));
        mvc.perform(put(STUDENTS + "/{id}", id).header("Authorization", admin)
                        .contentType(APPLICATION_JSON).content("""
                        {"phoneNumber":"+79997654321"}
                        """))
                .andExpect(status().isOk());
        mvc.perform(put(STUDENTS + "/{id}", id).header("Authorization", admin)
                        .contentType(APPLICATION_JSON).content("""
                        {"email":"partial@example.com"}
                        """))
                .andExpect(status().isOk());
        mvc.perform(get(STUDENTS + "/{id}", id).header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value("+79997654321"))
                .andExpect(jsonPath("$.email").value("partial@example.com"));
        mvc.perform(delete(STUDENTS + "/{id}", id).header("Authorization", admin))
                .andExpect(status().isOk());
        mvc.perform(get(STUDENTS + "/{id}", id).header("Authorization", admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingStudentReturnsNotFound() throws Exception {
        mvc.perform(get(STUDENTS + "/{id}", Long.MAX_VALUE)
                        .header("Authorization", bearer("teacher@example.com", "teacher")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statusCode").value(404));
    }

    @Test
    void rejectsMalformedBodyAndNonNumericId() throws Exception {
        String admin = bearer("admin@example.com", "admin");
        mvc.perform(post(STUDENTS + "/save").header("Authorization", admin)
                        .contentType(APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(STUDENTS + "/not-a-number").header("Authorization", admin))
                .andExpect(status().isBadRequest());
    }

    @Test
    void teacherCannotModifyStudents() throws Exception {
        String teacher = bearer("teacher@example.com", "teacher");
        mvc.perform(post(STUDENTS + "/save").header("Authorization", teacher)
                        .contentType(APPLICATION_JSON).content(NEW_STUDENT))
                .andExpect(status().isForbidden());
        mvc.perform(put(STUDENTS + "/1").header("Authorization", teacher)
                        .contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete(STUDENTS + "/1").header("Authorization", teacher))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousAndSuperAdminCannotReadStudents() throws Exception {
        mvc.perform(get(STUDENTS)).andExpect(status().isForbidden());
        mvc.perform(get(STUDENTS).header("Authorization", bearer("superadmin@example.com", "superAdmin")))
                .andExpect(status().isForbidden());
    }
}
