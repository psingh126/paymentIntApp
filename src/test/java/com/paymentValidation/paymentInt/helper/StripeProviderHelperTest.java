package com.paymentValidation.paymentInt.helper;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.http.HttpServiceEngine;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import com.paymentValidation.paymentInt.util.JsonUtil;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class StripeProviderHelperTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final StripeProviderHelper helper = new StripeProviderHelper(
            new StripeProviderClient(new HttpServiceEngine(builder)), new JsonUtil(new JsonMapper()), "test-key");
    private final PaymentRequest request = new PaymentRequest();

    StripeProviderHelperTest() {
        helper.setUrl("https://example.test/session");
        var item = new PaymentRequest.LineItem();
        item.setCurrency("inr");
        item.setQuantity(2);
        item.setProductName("Book & pen + case");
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
        var form = new LinkedMultiValueMap<String, String>();
        form.add("mode", "payment");
        form.add("success_url", "https://example.test/success");
        form.add("cancel_url", "https://example.test/cancel");
        form.add("line_items[0][quantity]", "2");
        form.add("line_items[0][price_data][currency]", "inr");
        form.add("line_items[0][price_data][unit_amount]", "500");
        form.add("line_items[0][price_data][product_data][name]", "Book & pen + case");
        server.expect(requestTo(helper.getUrl()))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(header("Idempotency-Key", "txn1"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().formData(form))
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

    @Test
    void rejectsMissingHostUrl() {
        var response = ResponseEntity.ok("""
                {"providerReference":"cs_1"}
                """);
        var error = assertThrows(ValidationException.class, () -> helper.processHttpResponse(response));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getHttpStatus());
        assertEquals("10013", error.getErrorCode());
    }

    @Test
    void acceptsStripeSessionIdAndUrl() {
        var response = ResponseEntity.ok("""
                {"id":"cs_123","url":"https://example.test/checkout"}
                """);
        var session = helper.processHttpResponse(response);
        assertEquals("cs_123", session.getProviderReference());
        assertEquals("https://example.test/checkout", session.getHostUrl());
    }

    @Test
    void preservesNestedStripeError() {
        var response = ResponseEntity.badRequest().body("""
                {"error":{"code":"invalid_amount","message":"Invalid amount","type":"invalid_request_error"}}
                """);
        var error = assertThrows(ValidationException.class, () -> helper.processHttpResponse(response));
        assertEquals("invalid_amount", error.getErrorCode());
        assertEquals("Invalid amount", error.getErrorMessage());
    }

    @Test
    void preservesMessageWithoutCode() {
        var response = ResponseEntity.badRequest().body("""
                {"error":{"message":"Missing currency"}}
                """);
        var error = assertThrows(ValidationException.class, () -> helper.processHttpResponse(response));
        assertEquals("Missing currency", error.getErrorMessage());
        assertEquals(HttpStatus.BAD_REQUEST, error.getHttpStatus());
        assertEquals(ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorCode(), error.getErrorCode());
    }

    @Test
    void usesFallbackForBlankMessage() {
        var response = ResponseEntity.internalServerError().body("""
                {"errorCode":"provider_error","errorMessage":"  "}
                """);
        var error = assertThrows(ValidationException.class, () -> helper.processHttpResponse(response));
        assertEquals("provider_error", error.getErrorCode());
        assertEquals(ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorMessage(), error.getErrorMessage());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, error.getHttpStatus());
    }
}
