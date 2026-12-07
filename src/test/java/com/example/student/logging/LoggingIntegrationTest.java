package com.example.student.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.student.support.IntegrationTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LoggingIntegrationTest extends IntegrationTestSupport {
    private Logger applicationLogger;
    private Level previousLevel;
    private CapturingAppender appender;

    @BeforeEach
    void captureApplicationLogs() {
        applicationLogger = (Logger) LoggerFactory.getLogger("com.example.student");
        previousLevel = applicationLogger.getLevel();
        applicationLogger.setLevel(Level.DEBUG);
        appender = new CapturingAppender();
        appender.start();
        applicationLogger.addAppender(appender);
    }

    @AfterEach
    void stopCapturing() {
        applicationLogger.detachAppender(appender);
        applicationLogger.setLevel(previousLevel);
        appender.stop();
    }

    @Test
    void correlatesSuccessfulRequestWithoutLeakingTokenOrQuery() throws Exception {
        String authorization = bearer("teacher@example.com", "teacher");
        appender.list.clear();

        MvcResult result = mvc.perform(get("/api/v1/student")
                        .param("secret", "private-query-value")
                        .header("Authorization", authorization))
                .andExpect(status().isOk()).andReturn();

        String requestId = result.getResponse().getHeader(RequestLoggingFilter.REQUEST_ID_HEADER);
        assertThat(UUID.fromString(requestId).toString()).isEqualTo(requestId);
        ILoggingEvent event = findEvent("http_request");
        assertThat(event.getLevel()).isEqualTo(Level.INFO);
        assertThat(event.getFormattedMessage()).contains("method=GET", "path=/api/v1/student", "status=200", "durationMs=");
        assertThat(event.getMDCPropertyMap()).containsEntry("requestId", requestId);
        assertThat(findEvent("students_listed").getLevel()).isEqualTo(Level.DEBUG);
        assertThat(messages()).doesNotContain(authorization, "private-query-value");
        assertThat(MDC.get(RequestLoggingFilter.REQUEST_ID)).isNull();
    }

    @Test
    void logsAuthenticationFailureWithoutPasswordOrEmail() throws Exception {
        String password = "never-log-this-password";
        login("admin@example.com", password).andExpect(status().isForbidden());

        assertThat(findEvent("authentication_failed").getLevel()).isEqualTo(Level.WARN);
        assertThat(findEvent("http_request").getFormattedMessage()).contains("status=403");
        assertThat(messages()).doesNotContain(password, "admin@example.com");
    }

    @Test
    void logsSuccessfulAuthenticationWithoutReturnedJwt() throws Exception {
        MvcResult result = login("admin@example.com", "admin").andExpect(status().isOk()).andReturn();
        String token = json.readTree(result.getResponse().getContentAsString()).get("token").asText();

        ILoggingEvent authentication = findEvent("authentication_succeeded");
        assertThat(authentication.getLevel()).isEqualTo(Level.INFO);
        assertThat(authentication.getMDCPropertyMap()).containsEntry("requestId",
                result.getResponse().getHeader(RequestLoggingFilter.REQUEST_ID_HEADER));
        assertThat(messages()).doesNotContain(token, "admin@example.com");
    }

    @Test
    void logsRejectedJwtWithoutCopyingItsValue() throws Exception {
        mvc.perform(get("/api/v1/student").header("Authorization", "Bearer private-invalid-token"))
                .andExpect(status().isUnauthorized());

        assertThat(findEvent("jwt_rejected").getLevel()).isEqualTo(Level.WARN);
        assertThat(findEvent("http_request").getFormattedMessage()).contains("status=401");
        assertThat(messages()).doesNotContain("private-invalid-token");
    }

    @Test
    void logsValidationErrorWithoutRequestBody() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON)
                        .content("{\"email\":\"invalid\",\"password\":\"secret-validation-password\"}"))
                .andExpect(status().isBadRequest());

        assertThat(findEvent("http_request").getLevel()).isEqualTo(Level.WARN);
        assertThat(findEvent("http_request").getFormattedMessage()).contains("status=400");
        assertThat(messages()).doesNotContain("secret-validation-password");
    }

    @Test
    void logsMissingEntityAtWarningLevel() throws Exception {
        mvc.perform(get("/api/v1/student/{id}", Long.MAX_VALUE)
                        .header("Authorization", bearer("teacher@example.com", "teacher")))
                .andExpect(status().isNotFound());

        ILoggingEvent event = findEvent("entity_not_found");
        assertThat(event.getLevel()).isEqualTo(Level.WARN);
        assertThat(event.getThrowableProxy()).isNull();
    }

    @Test
    void recordsStudentChangesUsingOnlyRecordId() throws Exception {
        String authorization = bearer("admin@example.com", "admin");
        MvcResult created = mvc.perform(post("/api/v1/student/save")
                        .header("Authorization", authorization).contentType(APPLICATION_JSON).content("""
                        {"name":"PrivateName","surname":"PrivateSurname","email":"private@example.com","phone_number":"+79990000000"}
                        """))
                .andExpect(status().isOk()).andReturn();
        long id = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(put("/api/v1/student/{id}", id).header("Authorization", authorization)
                        .contentType(APPLICATION_JSON).content("{\"email\":\"changed@example.com\"}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/v1/student/{id}", id).header("Authorization", authorization))
                .andExpect(status().isOk());

        assertThat(findEvent("student_created").getFormattedMessage()).contains("studentId=" + id);
        assertThat(findEvent("student_updated").getFormattedMessage()).contains("studentId=" + id);
        assertThat(findEvent("student_delete_completed").getFormattedMessage()).contains("studentId=" + id);
        assertThat(messages()).doesNotContain("PrivateName", "PrivateSurname", "private@example.com",
                "changed@example.com", "+79990000000");
    }

    private ILoggingEvent findEvent(String prefix) {
        return appender.list.stream().filter(event -> event.getFormattedMessage().startsWith(prefix))
                .findFirst().orElseThrow(() -> new AssertionError("Missing log event: " + prefix));
    }

    private String messages() {
        return appender.list.stream().map(ILoggingEvent::getFormattedMessage)
                .collect(java.util.stream.Collectors.joining("\n"));
    }

    private static class CapturingAppender extends ListAppender<ILoggingEvent> {
        @Override
        protected void append(ILoggingEvent event) {
            event.prepareForDeferredProcessing();
            super.append(event);
        }
    }
}
