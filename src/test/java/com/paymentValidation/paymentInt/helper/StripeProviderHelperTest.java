package com.paymentValidation.paymentInt.helper;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.http.HttpServiceEngine;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class StripeProviderHelperTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final StripeProviderHelper helper = new StripeProviderHelper(
            new StripeProviderClient(new HttpServiceEngine(builder)), new JsonMapper());
    private final PaymentRequest request = new PaymentRequest();

    StripeProviderHelperTest() {
        helper.setUrl("https://example.test/session");
        var item = new PaymentRequest.LineItem();
        item.setCurrency("inr");
        item.setQuantity(2);
        item.setProductName("Book");
        item.setUnitAmount(500);
        var payment = new PaymentRequest.Payment();
        payment.setMerchantTxnRef("txn1");
        payment.setLineItems(List.of(item));
        payment.setSuccessUrl("https://example.test/success");
        payment.setCancelUrl("https://example.test/cancel");
        request.setPayment(payment);
    }

    @Test
    void createsSession() {
        server.expect(requestTo(helper.getUrl()))
                .andExpect(header("Idempotency-Key", "txn1"))
                .andExpect(content().json("""
                    {"successUrl":"https://example.test/success","cancelUrl":"https://example.test/cancel",
                     "lineItems":[{"currency":"inr","amount":500,"quantity":2,"productName":"Book"}]}
                    """))
                .andRespond(withSuccess("""
                    {"providerReference":"cs_1","hostUrl":"https://example.test/pay"}
                    """, MediaType.APPLICATION_JSON));
        var session = helper.createCheckoutSession(request);
        assertEquals("cs_1", session.getProviderReference());
        assertEquals("https://example.test/pay", session.getHostUrl());
        server.verify();
    }

    @Test
    void preservesProviderError() {
        server.expect(requestTo(helper.getUrl())).andRespond(withBadRequest().body("""
                {"errorCode":"invalid_amount","errorMessage":"Invalid amount"}
                """));
        var error = assertThrows(ValidationException.class, () -> helper.createCheckoutSession(request));
        assertEquals("invalid_amount", error.getErrorCode());
        assertEquals("Invalid amount", error.getErrorMessage());
        assertEquals(HttpStatus.BAD_REQUEST, error.getHttpStatus());
    }

    @Test
    void rejectsMalformedResponse() {
        server.expect(requestTo(helper.getUrl())).andRespond(withServerError().body("unexpected"));
        var error = assertThrows(ValidationException.class, () -> helper.createCheckoutSession(request));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getHttpStatus());
    }
}
