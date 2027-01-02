package com.paymentValidation.paymentInt.security;

import com.paymentValidation.paymentInt.service.interfaces.HmacSHAService;
import com.paymentValidation.paymentInt.util.JsonUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Collections;



@Slf4j
public class HmacFilter extends OncePerRequestFilter {
   
    private final HmacSHAService hmacSHAService;
    private final JsonUtil jsonUtil;

    public HmacFilter(HmacSHAService hmacSHAService, 
        JsonUtil jsonUtil) {
        this.hmacSHAService = hmacSHAService;
        this.jsonUtil = jsonUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest jsonInput,
            HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        log.info("HmacFilter: doFilterInternal called for request to {}", jsonInput.getRequestURI());

        WrappedRequest wrappedRequest = new WrappedRequest(jsonInput);

        log.info("HmacFilter: Processing request to {}", wrappedRequest.getRequestURI());

        String incomingHmacSignature = wrappedRequest.getHeader("HMAC-Signature");
        if (incomingHmacSignature != null) {
            incomingHmacSignature = incomingHmacSignature.trim();
        }

        StringBuilder requestBody = new StringBuilder();
        BufferedReader reader = wrappedRequest.getReader();
        String line;
        while ((line = reader.readLine()) != null) {
            requestBody.append(line);
        }
        reader.close();

        String reqAsJson = jsonUtil.formattedJson(requestBody.toString());

        hmacSHAService.verifySignature(
                reqAsJson,
                incomingHmacSignature);

        log.info("HMAC signature validation successful for request to {}", wrappedRequest.getRequestURI());

        setAuthenticationInSecurityContext(wrappedRequest, incomingHmacSignature);

        filterChain.doFilter(wrappedRequest, response);
    }

    private void setAuthenticationInSecurityContext(
            HttpServletRequest jsonInput, String incomingHmacSignature) {

        SecurityContext context = SecurityContextHolder.createEmptyContext();

        HmacAuthenticationToken authentication = new HmacAuthenticationToken(
                "MERCHANT",
                null,
                Collections.emptyList());
        authentication.setDetails(incomingHmacSignature);

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);
        log.info("HmacFilter: Set authentication in SecurityContext for request to {}", jsonInput.getRequestURI());
    }

}
