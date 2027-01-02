package com.paymentValidation.paymentInt.config;

import com.paymentValidation.paymentInt.security.ExceptionHandlerFilter;
import com.paymentValidation.paymentInt.security.HmacFilter;
import com.paymentValidation.paymentInt.service.interfaces.HmacSHAService;
import com.paymentValidation.paymentInt.util.JsonUtil;

import java.security.Security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.session.DisableEncodeUrlFilter;

@Configuration

public class SecurityConfig {

    private final HmacSHAService hmacSHAService;
    private final JsonUtil jsonUtil;

    public SecurityConfig(HmacSHAService hmacSHAService, JsonUtil jsonUtil) {
        this.hmacSHAService = hmacSHAService;
        this.jsonUtil = jsonUtil;
    }
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/v1/payments/**", "/v1/checkout-sessions")

                .csrf(csrf -> csrf.disable())

                .addFilterBefore(new ExceptionHandlerFilter(jsonUtil),
                        DisableEncodeUrlFilter.class)

                // hmac authentication
                .addFilterAfter(new HmacFilter(hmacSHAService, jsonUtil),
                        LogoutFilter.class)

                .authorizeHttpRequests(authorize -> authorize
                        .anyRequest().permitAll())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        return http.build();
    }
}
