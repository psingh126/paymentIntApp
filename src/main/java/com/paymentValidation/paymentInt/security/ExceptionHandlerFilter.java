package com.paymentValidation.paymentInt.security;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.exception.GlobalException.ErrorResponse;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.util.JsonUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class ExceptionHandlerFilter extends OncePerRequestFilter {
    private final JsonUtil jsonUtil;

    public ExceptionHandlerFilter(JsonUtil jsonUtil) {
        this.jsonUtil = jsonUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } catch (RuntimeException | ServletException ex) {
            if (response.isCommitted()) {
                throw ex;
            }
            if (ex instanceof ValidationException validation) {
                writeError(response, validation.getHttpStatus(), validation.getErrorCode(),
                        validation.getErrorMessage());
            } else if (ex instanceof AuthenticationException) {
                writeError(response, HttpStatus.UNAUTHORIZED, "401", "Authentication required");
            } else if (ex instanceof AccessDeniedException) {
                writeError(response, HttpStatus.FORBIDDEN, "403", "Access denied");
            } else {
                logger.error("Payment request failed", ex);
                ErrorCodeEnum error = ErrorCodeEnum.GENERIC_ERROR;
                writeError(response, HttpStatus.INTERNAL_SERVER_ERROR, error.getErrorCode(),
                        error.getErrorMessage());
            }
        }
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String code,
                            String message) throws IOException {
        response.resetBuffer();
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8);
        response.getWriter().write(jsonUtil.convertObjectToJson(new ErrorResponse(code, message)));
    }
}
