package com.paymentValidation.paymentInt.helper;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.controller.PaymentController;
import com.paymentValidation.paymentInt.exception.GlobalException;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.service.impl.PaymentServiceImpl;
import com.paymentValidation.paymentInt.util.JsonUtil;
import com.paymentValidation.paymentInt.validationCache.ValidatorCache;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.core.io.support.ResourcePropertySource;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StripeProviderConfigurationTest {
    private AnnotationConfigApplicationContext start(MockEnvironment environment) throws IOException {
        environment.getPropertySources().addLast(new ResourcePropertySource("classpath:application.properties"));
        var context = new AnnotationConfigApplicationContext();
        context.setEnvironment(environment);
        context.register(PropertySourcesPlaceholderConfigurer.class, PaymentController.class,
                PaymentServiceImpl.class, StripeProviderHelper.class, GlobalException.class);
        context.registerBean(JsonUtil.class, () -> new JsonUtil(new JsonMapper()));
        context.registerBean(StripeProviderClient.class, () -> mock(StripeProviderClient.class));
        context.registerBean(ValidatorCache.class, () -> mock(ValidatorCache.class));
        context.refresh();
        return context;
    }

    @Test
    void missingEndpointAllowsStartupAndBlocksCheckoutBeforeValidation() throws Exception {
        try (var context = start(new MockEnvironment().withProperty("stripe.secret-key", "test-key"))) {
            var mvc = MockMvcBuilders.standaloneSetup(context.getBean(PaymentController.class))
                    .setControllerAdvice(context.getBean(GlobalException.class)).build();
            mvc.perform(post("/v1/payments/create").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest());
            mvc.perform(post("/v1/payments/create").contentType(MediaType.APPLICATION_JSON).content("""
                    {
                      "user": {"endUserId": "user1"},
                      "payment": {
                        "totalAmount": 100, "currency": "USD", "paymentType": "SALE",
                        "paymentMethod": "APM", "provider": "STRIPE", "merchantTxnRef": "txn1",
                        "cancelUrl": "https://example.test/cancel", "successUrl": "https://example.test/success",
                        "lineItems": [{"quantity": 1, "currency": "USD", "productName": "Book", "unitAmount": 100}]
                      }
                    }
                    """))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.errorCode").value("10012"));
            verifyNoInteractions(context.getBean(ValidatorCache.class), context.getBean(StripeProviderClient.class));
        }
    }

    @Test
    void missingSecretKeyBlocksCheckout() throws IOException {
        try (var context = start(new MockEnvironment().withProperty("stripe-url", "https://example.test/session"))) {
            var helper = context.getBean(StripeProviderHelper.class);
            var error = assertThrows(ValidationException.class, helper::requireConfigured);
            assertEquals(503, error.getHttpStatus().value());
            verifyNoInteractions(context.getBean(StripeProviderClient.class));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"stripe-url", "STRIPE_URL", "stripe.url", "Stripe_URL"})
    void resolvesProviderEndpoint(String key) throws IOException {
        String endpoint = "http://stripe-provider.test/checkout";
        try (var context = start(new MockEnvironment().withProperty(key, endpoint)
                .withProperty("stripe.secret-key", "test-key"))) {
            var helper = context.getBean(StripeProviderHelper.class);
            assertEquals(endpoint, helper.getUrl());
            helper.requireConfigured();
        }
    }
}
