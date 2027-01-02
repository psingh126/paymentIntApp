package com.paymentValidation.paymentInt;

import com.paymentValidation.paymentInt.config.SecurityConfig;
import com.paymentValidation.paymentInt.service.impl.HmacSHAImpl;
import com.paymentValidation.paymentInt.util.JsonUtil;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.support.TestPropertySourceUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HmacConfigTest {
    @Configuration
    @EnableWebSecurity
    @Import({SecurityConfig.class, HmacSHAImpl.class})
    static class TestConfig {
        @Bean JsonUtil jsonUtil() { return new JsonUtil(new JsonMapper()); }
    }

    @RestController
    static class Echo {
        @PostMapping("/**")
        String echo(@RequestBody String body) { return body; }
    }

    @Test
    void signsCanonicalUtf8PaymentJson() {
        var signer = new HmacSHAImpl("test-only", new JsonUtil(new JsonMapper()));
        String body = """
                {
                  "user": {"firstName": "José", "email": null},
                  "payment": {"totalAmount": 500, "currency": "INR"}
                }
                """;
        assertEquals("kwASlNPWKjwmxvLY2pIUmdMcjTHIg7mBAFoU1Yfmj/g=", signer.generateHmacSignature(body));
    }

    @Test
    void authenticatesOnlySignedPaymentsAndPreservesBody() throws Exception {
        try (var context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            TestPropertySourceUtils.addInlinedPropertiesToEnvironment(context, "secret-key=test-only");
            context.register(TestConfig.class);
            context.refresh();
            var mvc = MockMvcBuilders.standaloneSetup(new Echo())
                    .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
            String body = "{ \"user\":null, \"payment\":null }";
            // Canonicalization strips null fields, so the signed payload is "{}".
            String signature = context.getBean(HmacSHAImpl.class).generateHmacSignature(body);
            // Base64 of the raw 32-byte HMAC-SHA256 digest (44 chars) for the test key.
            assertEquals("co1S31FuqZak1+fZV/iPhQZu0xRkebFh/dQRYuhBHns=", signature);
            for (String path : new String[]{"/v1/payments/create", "/v1/payments/validate", "/v1/checkout-sessions"}) {
                mvc.perform(post(path).contentType("application/json")
                        .header("HMAC-Signature", signature).content(body))
                        .andExpect(status().isOk()).andExpect(content().string(body));
                mvc.perform(post(path).contentType("application/json")
                        .header("HMAC-Signature", " \t" + signature + " ").content(body))
                        .andExpect(status().isOk()).andExpect(content().string(body));
                mvc.perform(post(path).header("HMAC-Signature", signature.toLowerCase(java.util.Locale.ROOT))
                        .content(body))
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.errorCode").value("10008"));
                mvc.perform(post(path).header("HMAC-Signature", "   ").content(body))
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.errorCode").value("10007"));
                mvc.perform(post(path).header("HMAC-Signature", "invalid").content(body))
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.errorCode").value("10008"));
                mvc.perform(post(path).content(body))
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.errorCode").value("10007"));
                mvc.perform(post(path).header("HMAC-Signature", signature)
                        .content("{\"payment\":{\"totalAmount\":10}}"))
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.errorCode").value("10008"));
                mvc.perform(post(path).header("HMAC-Signature", signature).content("{"))
                        .andExpect(status().isBadRequest());
            }
        }
    }
}
