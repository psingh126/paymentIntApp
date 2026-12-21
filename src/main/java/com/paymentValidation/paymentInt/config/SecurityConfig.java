// package com.paymentValidation.paymentInt.config;

// import com.paymentValidation.paymentInt.security.ExceptionHandlerFilter;
// import com.paymentValidation.paymentInt.security.PaymentHmacFilter;
// import com.paymentValidation.paymentInt.service.interfaces.HmacSHAService;
// import com.paymentValidation.paymentInt.util.JsonUtil;
// import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
// import org.springframework.security.web.util.matcher.OrRequestMatcher;
// import org.springframework.context.annotation.Bean;
// import org.springframework.context.annotation.Configuration;
// import org.springframework.security.config.annotation.web.builders.HttpSecurity;
// import org.springframework.security.config.http.SessionCreationPolicy;
// import org.springframework.security.web.SecurityFilterChain;
// import org.springframework.security.web.authentication.logout.LogoutFilter;
// import org.springframework.security.web.session.DisableEncodeUrlFilter;

// @Configuration
// public class SecurityConfig {

//     private final HmacSHAService hmacService;
//     private final JsonUtil jsonUtil;

//     public SecurityConfig(HmacSHAService hmacService, JsonUtil jsonUtil) {
//         this.hmacService = hmacService;
//         this.jsonUtil = jsonUtil;
//     }

//     @Bean
//     public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
//         var paths = PathPatternRequestMatcher.withDefaults();
//         var payments = new OrRequestMatcher(paths.matcher("/v1/payments/**"), paths.matcher("/payment/**"));
//         return http
//                 .securityMatcher(payments)
//                 .csrf(csrf -> csrf.disable())
//                 .addFilterBefore(new ExceptionHandlerFilter(jsonUtil), DisableEncodeUrlFilter.class)
//                 .addFilterAfter(new PaymentHmacFilter(payments, hmacService, jsonUtil), LogoutFilter.class)
//                 .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
//                 .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
//                 .build();
//     }
// }
