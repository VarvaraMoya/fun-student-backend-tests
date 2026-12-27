package com.example.student.documentation;

import com.example.student.support.IntegrationTestSupport;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OpenApiIntegrationTest extends IntegrationTestSupport {
    @Test
    void specificationIsPublicAndDocumentsEveryControllerWithBearerAuthentication() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("REST API учёта студентов"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/student'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/student/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/student/{id}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/student/{id}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/student/save'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/student/info/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/users/{id}'].put.parameters[0].name").value("id"))
                .andExpect(jsonPath("$.paths['/api/v1/users/{id}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/save'].post").exists());
    }

    @Test
    void swaggerPageAssetsAndConfigurationAreAvailableWithoutLogin() throws Exception {
        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Swagger UI")));
        mvc.perform(get("/swagger-ui/swagger-ui-bundle.js"))
                .andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/v3/api-docs"));
    }

    @Test
    void businessEndpointsStillRejectAnonymousRequests() throws Exception {
        mvc.perform(get("/api/v1/student")).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/users")).andExpect(status().isForbidden());
    }
}
