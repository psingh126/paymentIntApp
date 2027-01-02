package com.paymentValidation.paymentInt.service.impl;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.controller.CheckoutSessionController;
import com.paymentValidation.paymentInt.helper.StripeProviderHelper;
import com.paymentValidation.paymentInt.http.HttpServiceEngine;
import com.paymentValidation.paymentInt.util.JsonUtil;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CheckoutSessionImplTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer stripe = MockRestServiceServer.bindTo(builder).build();
    private final MockMvc mvc;

    CheckoutSessionImplTest() {
        var engine = new HttpServiceEngine(builder);
        var client = new StripeProviderClient(engine);
        var helper = new StripeProviderHelper(client, new JsonUtil(new JsonMapper()), "test-key");
        helper.setUrl("https://example.test/sessions");
        var controller = new CheckoutSessionController(new CheckoutSessionImpl(new StripeClient(engine), helper));
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void sendsCheckoutFormAndReturnsHostedPageUrl() throws Exception {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("mode", "payment");
        form.add("success_url", "https://example.test/success");
        form.add("cancel_url", "https://example.test/cancel");
        form.add("line_items[0][quantity]", "2");
        form.add("line_items[0][price_data][currency]", "inr");
        form.add("line_items[0][price_data][unit_amount]", "500");
        form.add("line_items[0][price_data][product_data][name]", "Book");
        stripe.expect(requestTo("https://example.test/sessions"))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(headerDoesNotExist("Idempotency-Key"))
                .andExpect(content().formData(form))
                .andRespond(withSuccess("""
                        {"id":"cs_123","url":"https://example.test/pay"}
                        """, MediaType.APPLICATION_JSON));

        mvc.perform(post("/v1/checkout-sessions").contentType(MediaType.APPLICATION_JSON).content("""
                {"successUrl":"https://example.test/success","cancelUrl":"https://example.test/cancel",
                 "lineItems":[{"productName":"Book","currency":"INR","quantity":2,"unitAmount":500}]}
                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.providerReference").value("cs_123"))
                .andExpect(jsonPath("$.hostedPageUrl").value("https://example.test/pay"));
        stripe.verify();
    }

    @Test
    void rejectsIncompleteItemsBeforeCallingStripe() throws Exception {
        mvc.perform(post("/v1/checkout-sessions").contentType(MediaType.APPLICATION_JSON).content("""
                {"successUrl":"https://example.test/success","cancelUrl":"https://example.test/cancel",
                 "lineItems":[{"quantity":2}]}
                """))
                .andExpect(status().isBadRequest());
        stripe.verify();
    }
}
