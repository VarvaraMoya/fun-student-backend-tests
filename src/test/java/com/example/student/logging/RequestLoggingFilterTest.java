package com.example.student.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestLoggingFilterTest {
    private final RequestLoggingFilter filter = new RequestLoggingFilter();
    private final Logger logger = (Logger) LoggerFactory.getLogger(RequestLoggingFilter.class);
    private ListAppender<ILoggingEvent> appender;
    private Level previousLevel;

    @BeforeEach
    void attachAppender() {
        previousLevel = logger.getLevel();
        logger.setLevel(Level.INFO);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void detachAppender() {
        logger.detachAppender(appender);
        logger.setLevel(previousLevel);
        appender.stop();
        MDC.remove(RequestLoggingFilter.REQUEST_ID);
    }

    @Test
    void skipsNonApiRequests() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/favicon.ico"), response,
                (request, result) -> result.getWriter().write("icon"));

        assertThat(appender.list).isEmpty();
        assertThat(response.getHeader(RequestLoggingFilter.REQUEST_ID_HEADER)).isNull();
        assertThat(response.getContentAsString()).isEqualTo("icon");
    }

    @Test
    void restoresPreviousContextAndIgnoresCallerSuppliedId() throws Exception {
        MDC.put(RequestLoggingFilter.REQUEST_ID, "outer-operation");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");
        request.addHeader(RequestLoggingFilter.REQUEST_ID_HEADER, "untrusted-id");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> {});

        assertThat(response.getHeader(RequestLoggingFilter.REQUEST_ID_HEADER))
                .isNotEqualTo("untrusted-id").isNotEqualTo("outer-operation");
        assertThat(MDC.get(RequestLoggingFilter.REQUEST_ID)).isEqualTo("outer-operation");
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 400, 500})
    void choosesLevelFromResponseStatus(int status) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/api/test"), response,
                (request, result) -> response.setStatus(status));

        Level expected = status >= 500 ? Level.ERROR : status >= 400 ? Level.WARN : Level.INFO;
        assertThat(appender.list).hasSize(1);
        assertThat(appender.list.getFirst().getLevel()).isEqualTo(expected);
        assertThat(appender.list.getFirst().getFormattedMessage()).contains("status=" + status);
        assertThat(MDC.get(RequestLoggingFilter.REQUEST_ID)).isNull();
    }

    @Test
    void logsServerErrorAndRethrowsRuntimeException() {
        assertThatThrownBy(() -> filter.doFilter(new MockHttpServletRequest("GET", "/api/test"),
                new MockHttpServletResponse(), (request, result) -> {
                    throw new IllegalStateException("private-exception-detail");
                })).isInstanceOf(IllegalStateException.class);

        assertFailure("IllegalStateException");
    }

    @Test
    void logsServerErrorAndRethrowsIoException() {
        assertThatThrownBy(() -> filter.doFilter(new MockHttpServletRequest("GET", "/api/test"),
                new MockHttpServletResponse(), (request, result) -> {
                    throw new IOException("private-exception-detail");
                })).isInstanceOf(IOException.class);

        assertFailure("IOException");
    }

    @Test
    void logsServerErrorAndRethrowsServletException() {
        assertThatThrownBy(() -> filter.doFilter(new MockHttpServletRequest("GET", "/api/test"),
                new MockHttpServletResponse(), (request, result) -> {
                    throw new ServletException("private-exception-detail");
                })).isInstanceOf(ServletException.class);

        assertFailure("ServletException");
    }

    private void assertFailure(String type) {
        assertThat(appender.list).hasSize(1);
        ILoggingEvent event = appender.list.getFirst();
        assertThat(event.getLevel()).isEqualTo(Level.ERROR);
        assertThat(event.getFormattedMessage()).contains("status=500", "failure=" + type)
                .doesNotContain("private-exception-detail");
        assertThat(MDC.get(RequestLoggingFilter.REQUEST_ID)).isNull();
    }
}
