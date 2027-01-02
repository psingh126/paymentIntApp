package com.paymentValidation.paymentInt.client;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.http.HttpServiceEngine;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;

class StripeProviderClientTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final StripeProviderClient client = new StripeProviderClient(new HttpServiceEngine(builder));

    @Test
    void returnsValidationDetailsForMissingRequest() {
        var response = client.makeHttpCall(null);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(ErrorCodeEnum.INVALID_HTTP_REQUEST.getErrorMessage(), response.getBody());
    }

    @Test
    void returnsBadGatewayWithoutRetryingPayment() {
        String url = "https://example.test/payment";
        server.expect(requestTo(url)).andRespond(withException(new IOException("connection lost")));
        var response = client.makeHttpCall(new HttpRequest("payment", HttpMethod.POST, url, new HttpHeaders()));
        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());
        assertEquals(ErrorCodeEnum.HTTP_REQUEST_FAILED.getErrorMessage(), response.getBody());
        server.verify();
    }
}
