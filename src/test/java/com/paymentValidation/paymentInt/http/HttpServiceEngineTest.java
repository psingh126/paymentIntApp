package com.paymentValidation.paymentInt.http;

import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class HttpServiceEngineTest {
    private static final String URL = "https://example.test/payment";
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final HttpServiceEngine engine = new HttpServiceEngine(builder);

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"CREATED", "BAD_REQUEST", "SERVICE_UNAVAILABLE", "GATEWAY_TIMEOUT"})
    void preservesResponseAndSendsRequest(HttpStatus status) {
        var headers = new HttpHeaders();
        headers.set("X-Request-Id", "123");
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Request-Id", "123")).andExpect(content().string("request"))
                .andRespond(withStatus(status).header("X-Response-Id", "456").body("response"));
        var response = engine.executeRequest(new HttpRequest("request", HttpMethod.POST, URL, headers));
        assertEquals(status, response.getStatusCode());
        assertEquals("456", response.getHeaders().getFirst("X-Response-Id"));
        assertEquals("response", response.getBody());
        server.verify();
    }

    @Test
    void acceptsBodylessRequestAndEmptyErrorResponse() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.NOT_FOUND).header("X-Id", "42"));
        var response = engine.executeRequest(new HttpRequest(null, HttpMethod.GET, URL, null));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("42", response.getHeaders().getFirst("X-Id"));
        assertNull(response.getBody());
        server.verify();
    }

    @Test
    void rejectsInvalidRequestsBeforeSending() {
        assertThrows(ValidationException.class, () -> engine.executeRequest(null));
        assertThrows(ValidationException.class, () -> engine.executeRequest(new HttpRequest()));
        for (String url : new String[]{"", "bad url", "/relative", "file:///test"}) {
            var ex = assertThrows(ValidationException.class,
                    () -> engine.executeRequest(new HttpRequest(null, HttpMethod.GET, url, null)));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
            assertEquals("10011", ex.getErrorCode());
        }
    }

    @Test
    void mapsTransportFailureToBadGateway() {
        server.expect(requestTo(URL)).andRespond(withException(new IOException("connection failed")));
        var ex = assertThrows(ValidationException.class,
                () -> engine.executeRequest(new HttpRequest(null, HttpMethod.GET, URL, null)));
        assertEquals(HttpStatus.BAD_GATEWAY, ex.getHttpStatus());
        assertEquals("10012", ex.getErrorCode());
        assertEquals("Unable to obtain a response from the upstream service.", ex.getErrorMessage());
        server.verify();
    }
}
