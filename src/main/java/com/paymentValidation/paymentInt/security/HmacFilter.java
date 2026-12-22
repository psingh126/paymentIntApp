package com.paymentValidation.paymentInt.security;

import com.paymentValidation.paymentInt.service.interfaces.HmacSHAService;
import com.paymentValidation.paymentInt.util.JsonUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.core.JacksonException;

import java.io.IOException;
import java.util.List;


@Slf4j
public final class HmacFilter extends OncePerRequestFilter {
    private static final String SIGNATURE_HEADER = "Hmac-Signature";
    private final HmacSHAService hmacService;
    private final JsonUtil jsonUtil;

    public HmacFilter(HmacSHAService hmacService, JsonUtil jsonUtil) {
        this.hmacService = hmacService;
        this.jsonUtil = jsonUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        String signature = request.getHeader(SIGNATURE_HEADER);
        if (signature == null || signature.isBlank()) {
            log.warn("Payment authentication rejected because {} is missing or blank", SIGNATURE_HEADER);
            throw new BadCredentialsException("Missing payment signature");
        }

        WrappedRequest wrapped;
        String canonical;
        try {
            wrapped = new WrappedRequest(request);
            canonical = jsonUtil.canonicalPaymentJson(wrapped.getBody());
        } catch (WrappedRequest.BodyTooLargeException ex) {
            response.sendError(413);
            return;
        } catch (JacksonException | IllegalArgumentException ex) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        if (!hmacService.verifyHmacSHA(canonical, signature)) {
            throw new BadCredentialsException("Invalid payment signature");
        }

        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new HmacAuthenticationToken("payment-client", null, List.of()));
        SecurityContextHolder.setContext(context);
        chain.doFilter(wrapped, response);
    }
}
