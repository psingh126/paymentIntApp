package com.paymentValidation.paymentInt.exception;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionTest {
    private final GlobalException handler = new GlobalException();

    @Test
    void preservesValidationStatusAndMessage() {
        var ex = new ValidationException("10012", "Upstream failure", HttpStatus.BAD_GATEWAY);
        var response = handler.handleValidationException(ex);
        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());
        assertEquals("Upstream failure", response.getBody().getMessage());
        assertEquals("10012", response.getBody().getErrorCode());
        assertEquals(HttpStatus.BAD_GATEWAY, response.getBody().getHttpStatus());
    }

    @Test
    void defaultsMissingStatusToBadRequest() {
        var ex = new ValidationException("10010", "Duplicate transaction", null);
        var response = handler.handleValidationException(ex);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(ex.getErrorMessage(), response.getBody().getMessage());
        assertEquals(HttpStatus.BAD_REQUEST, response.getBody().getHttpStatus());
    }

    @Test
    void hidesParserDetails() {
        var ex = new HttpMessageNotReadableException("Internal detail", new MockHttpInputMessage(new byte[0]));
        var response = handler.handleHttpMessageNotReadableException(ex);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(ErrorCodeEnum.INVALID_JSON_BODY.getErrorMessage(), response.getBody());
    }

    @Test
    void reportsFieldErrorsWithoutGenericServerMessage() throws Exception {
        var result = new BeanPropertyBindingResult(new Object(), "payment");
        result.addError(new FieldError("payment", "currency", "Required"));
        var method = GlobalException.class.getMethod("handleValidationException", ValidationException.class);
        var ex = new MethodArgumentNotValidException(new MethodParameter(method, 0), result);
        var response = handler.handleMethodArgumentNotValidException(ex);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid request fields. currency: Required", response.getBody().getMessage());
    }
}
