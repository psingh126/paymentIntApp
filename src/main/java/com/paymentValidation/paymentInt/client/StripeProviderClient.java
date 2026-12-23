package com.paymentValidation.paymentInt.client;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.http.HttpServiceEngine;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Data
@AllArgsConstructor(onConstructor_ = @Autowired)
@NoArgsConstructor
@Slf4j
@Component
public class StripeProviderClient {
    private HttpServiceEngine httpServiceEngine;

    public ResponseEntity<String> httpCall(HttpRequest httpRequest) {
        log.info("Sending Stripe HTTP request with method {}", httpRequest == null ? null : httpRequest.getMethod());
        ResponseEntity<String> response = httpServiceEngine.executeRequest(httpRequest);
        log.info("Received Stripe HTTP response with status {}", response.getStatusCode().value());
        return response;
    }

    public ResponseEntity<String> fallbackProcessPayment(
        HttpRequest httpRequest, Throwable t) {

    if (t instanceof ValidationException) {
        ValidationException ex = (ValidationException) t;
        return ResponseEntity.status(ex.getHttpStatus())
                .body(ex.getErrorMessage());
    }

    return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
            .body(ErrorCodeEnum.HTTP_REQUEST_FAILED.getErrorMessage());
}






}
