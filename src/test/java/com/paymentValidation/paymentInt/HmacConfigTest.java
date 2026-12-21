package com.paymentValidation.paymentInt;

import com.paymentValidation.paymentInt.config.Config;
import com.paymentValidation.paymentInt.service.impl.HamcSHAImpl;
import com.paymentValidation.paymentInt.util.JsonUtil;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HmacConfigTest {
    @Configuration
    @EnableWebSecurity
    @Import(Config.class)
    static class TestConfig {
        @Bean HamcSHAImpl signer() { return new HamcSHAImpl("test-only"); }
        @Bean JsonUtil jsonUtil() { return new JsonUtil(new JsonMapper()); }
    }

    @RestController
    static class Echo {
        @PostMapping("/**")
        String echo(@RequestBody String body) { return body; }
    }

    @Test
    void authenticatesOnlySignedPaymentsAndPreservesBody() throws Exception {
        try (var context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            context.register(TestConfig.class);
            context.refresh();
            var mvc = MockMvcBuilders.standaloneSetup(new Echo())
                    .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
            String body = "{ \"user\":null, \"payment\":null }";
            String signature = context.getBean(HamcSHAImpl.class)
                    .generateHmacSHA("{\"payment\":null,\"user\":null}");
            for (String path : new String[]{"/v1/payment/validate", "/v1/payments/validate"}) {
                mvc.perform(post(path).contentType("application/json")
                        .header("X-Signature", signature).content(body))
                        .andExpect(status().isOk()).andExpect(content().string(body));
                mvc.perform(post(path).content(body)).andExpect(status().isUnauthorized());
                mvc.perform(post(path).header("X-Signature", signature)
                        .content("{\"payment\":{\"totalAmount\":10}}"))
                        .andExpect(status().isUnauthorized());
                mvc.perform(post(path).header("X-Signature", signature).content("{"))
                        .andExpect(status().isBadRequest());
            }
        }
    }
}
