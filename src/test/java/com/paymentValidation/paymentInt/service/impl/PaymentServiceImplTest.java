package com.paymentValidation.paymentInt.service.impl;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.helper.StripeProviderHelper;
import com.paymentValidation.paymentInt.http.HttpServiceEngine;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.pojo.PaymentRes;
import com.paymentValidation.paymentInt.repository.MerchantPaymentReqRepo;
import com.paymentValidation.paymentInt.service.impl.validator.DuplicationTxnCheck;
import com.paymentValidation.paymentInt.util.JsonUtil;
import com.paymentValidation.paymentInt.validationCache.ValidatorCache;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class PaymentServiceImplTest {
    @Test
    void missingDuplicateRuleBlocksCheckout() {
        var cache = mock(ValidatorCache.class);
        when(cache.getValidatorRules()).thenReturn(List.of("PAYMENT_ATTEMPT_THRESHOLD_RULE"));
        var client = mock(StripeProviderClient.class);
        try (var context = new GenericApplicationContext()) {
            context.refresh();
            var service = new PaymentServiceImpl(context, client, mock(StripeProviderHelper.class), cache);
            var error = assertThrows(ValidationException.class, () -> service.createPayment(new PaymentRequest()));
            assertEquals("10002", error.getErrorCode());
            verifyNoInteractions(client);
        }
    }

    @Test
    void duplicateTransactionStopsBeforeStripeCall() {
        var cache = mock(ValidatorCache.class);
        when(cache.getValidatorRules()).thenReturn(List.of("DUPLICATION_TXN_RULE"));
        var client = mock(StripeProviderClient.class);
        var repo = mock(MerchantPaymentReqRepo.class);
        when(repo.save(any())).thenThrow(new DataIntegrityViolationException("duplicate merchant reference"));
        var request = new PaymentRequest();
        request.setUser(new PaymentRequest.User());
        request.getUser().setEndUserId("user1");
        request.setPayment(new PaymentRequest.Payment());
        request.getPayment().setMerchantTxnRef("txn1");
        try (var context = new GenericApplicationContext()) {
            context.registerBean(DuplicationTxnCheck.class, () -> new DuplicationTxnCheck(
                    repo, new JsonUtil(new JsonMapper())));
            context.refresh();
            var service = new PaymentServiceImpl(context, client, mock(StripeProviderHelper.class), cache);
            var error = assertThrows(ValidationException.class, () -> service.createPayment(request));
            assertEquals("10010", error.getErrorCode());
            verifyNoInteractions(client);
        }
    }

    @Test
    void cachedRuleRejectsMissingReferenceBeforeStripeCall() {
        var cache = mock(ValidatorCache.class);
        when(cache.getValidatorRules()).thenReturn(List.of("DUPLICATION_TXN_RULE"));
        var client = mock(StripeProviderClient.class);
        var helper = mock(StripeProviderHelper.class);
        try (var context = new GenericApplicationContext()) {
            context.registerBean(DuplicationTxnCheck.class, () -> new DuplicationTxnCheck(
                    mock(MerchantPaymentReqRepo.class), new JsonUtil(new JsonMapper())));
            context.refresh();
            var service = new PaymentServiceImpl(context, client, helper, cache);

            var error = assertThrows(ValidationException.class, () -> service.createPayment(new PaymentRequest()));
            assertEquals("10014", error.getErrorCode());
            verify(cache).getValidatorRules();
            verify(helper).requireConfigured();
            verifyNoMoreInteractions(helper);
            verifyNoInteractions(client);
        }
    }

    @Test
    void runsOnlyDuplicateCheckWithLegacyCachedRulesAndMapsCheckoutSession() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var client = new StripeProviderClient(new HttpServiceEngine(builder));
        var json = new JsonUtil(new JsonMapper());
        var helper = new StripeProviderHelper(client, json, "test-key");
        helper.setUrl("https://example.test/session");
        server.expect(requestTo(helper.getUrl()))
                .andExpect(header("Idempotency-Key", "txn1"))
                .andRespond(withSuccess("""
                        {"id":"cs_1","url":"https://example.test/pay"}
                        """, MediaType.APPLICATION_JSON));

        var request = new PaymentRequest();
        var payment = new PaymentRequest.Payment();
        payment.setMerchantTxnRef("txn1");
        payment.setSuccessUrl("https://example.test/success");
        payment.setCancelUrl("https://example.test/cancel");
        var item = new PaymentRequest.LineItem();
        item.setQuantity(1);
        item.setProductName("Book");
        item.setCurrency("USD");
        item.setUnitAmount(100);
        payment.setLineItems(List.of(item));
        request.setPayment(payment);
        try (var context = new GenericApplicationContext()) {
            var validator = mock(DuplicationTxnCheck.class);
            context.registerBean(DuplicationTxnCheck.class, () -> validator);
            context.refresh();
            var cache = mock(ValidatorCache.class);
            when(cache.getValidatorRules()).thenReturn(List.of("DUPLICATION_TXN_RULE", "PAYMENT_ATTEMPT_THRESHOLD_RULE"));
            var service = new PaymentServiceImpl(context, client, helper, cache);

            PaymentRes result = service.createPayment(request);
            verify(validator).validatePayment(request);
            assertEquals("cs_1", result.getId());
            assertEquals("https://example.test/pay", result.getHostedPageUrl());
            server.verify();
        }
    }
}
