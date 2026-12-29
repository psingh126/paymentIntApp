package com.paymentValidation.paymentInt.service.impl;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.helper.StripeProviderHelper;
import com.paymentValidation.paymentInt.http.HttpServiceEngine;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.pojo.PaymentRes;
import com.paymentValidation.paymentInt.service.impl.validator.DuplicationTxnCheck;
import com.paymentValidation.paymentInt.util.JsonUtil;
import com.paymentValidation.paymentInt.validationValidatorCache.ValidatorCache;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class PaymentServiceImplTest {
    @Test
    void cachedRuleRejectsMissingReferenceBeforeStripeCall() {
        var cache = mock(ValidatorCache.class);
        when(cache.getValidatorRules()).thenReturn(List.of("DUPLICATION_TXN_CHECK"));
        var client = mock(StripeProviderClient.class);
        var helper = mock(StripeProviderHelper.class);
        try (var context = new GenericApplicationContext()) {
            context.registerBean(DuplicationTxnCheck.class);
            context.refresh();
            var service = new PaymentServiceImpl(context, client, helper, cache);

            assertThrows(ValidationException.class, () -> service.createPayment(new PaymentRequest(), null));
            verify(cache).getValidatorRules();
            verifyNoInteractions(client, helper);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void mapsCheckoutSessionWithOrWithoutPaymentDetails(boolean includeDetails) {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var client = new StripeProviderClient(new HttpServiceEngine(builder));
        var json = new JsonUtil(new JsonMapper());
        var helper = new StripeProviderHelper(client, json);
        helper.setUrl("https://example.test/session");
        server.expect(requestTo(helper.getUrl()))
                .andExpect(header("Idempotency-Key", "txn1"))
                .andRespond(withSuccess("""
                        {"id":"cs_1","url":"https://example.test/pay"}
                        """, MediaType.APPLICATION_JSON));

        var request = new PaymentRequest();
        var payment = new PaymentRequest.Payment();
        payment.setMerchantTxnRef("txn1");
        request.setPayment(payment);
        try (var context = new GenericApplicationContext()) {
            context.registerBean(DuplicationTxnCheck.class);
            context.refresh();
            var cache = mock(ValidatorCache.class);
            when(cache.getValidatorRules()).thenReturn(List.of("DUPLICATION_TXN_CHECK"));
            var service = new PaymentServiceImpl(context, client, helper, cache);

            PaymentRes result = service.createPayment(request, includeDetails ? json.paymentDetails(request) : null);
            assertEquals("cs_1", result.getId());
            assertEquals("https://example.test/pay", result.getHostedPageUrl());
            server.verify();
        }
    }
}
