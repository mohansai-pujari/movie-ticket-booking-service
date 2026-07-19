package com.movieticket.booking.commonutil;

import com.movieticket.booking.AbstractIntegrationTest;
import com.movieticket.booking.commonutil.constant.HeaderConstants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ErrorHandlingIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Invalid path variable returns 400 with VALIDATION_ERROR and ErrorResponse shape")
    void invalidPathVariableReturnsStructuredError() throws Exception {
        mockMvc.perform(get("/v1/movies/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value(notNullValue(String.class)))
                .andExpect(jsonPath("$.path").value("/v1/movies/not-a-number"))
                .andExpect(jsonPath("$.correlationId").value(notNullValue(String.class)))
                .andExpect(jsonPath("$.timestamp").value(notNullValue(String.class)));
    }

    @Test
    @DisplayName("Unknown API path returns 404 with RESOURCE_NOT_FOUND")
    void unknownPathReturnsStructuredError() throws Exception {
        mockMvc.perform(get("/v1/this-endpoint-does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/v1/this-endpoint-does-not-exist"));
    }

    @Test
    @DisplayName("Unsupported HTTP method returns 405 with METHOD_NOT_ALLOWED")
    void unsupportedMethodReturnsStructuredError() throws Exception {
        mockMvc.perform(put("/v1/mock/admin-configs/seed"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("Unsupported media type returns 415 with UNSUPPORTED_MEDIA_TYPE")
    void unsupportedMediaTypeReturnsStructuredError() throws Exception {
        mockMvc.perform(post("/v1/bookings")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("not-json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    @DisplayName("Error responses echo correlation id from request header")
    void correlationIdIsEchoedInErrorResponse() throws Exception {
        mockMvc.perform(get("/v1/movies/999999")
                        .header(HeaderConstants.CORRELATION_ID, "test-correlation-123"))
                .andExpect(status().isNotFound())
                .andExpect(header().string(HeaderConstants.CORRELATION_ID, "test-correlation-123"))
                .andExpect(jsonPath("$.correlationId").value("test-correlation-123"));
    }
}
