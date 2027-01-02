package com.paymentValidation.paymentInt.client;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.http.HttpServiceEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StripeProviderClient {

    private final HttpServiceEngine httpServiceEngine;

    /**
     * Sends the prepared request to the Stripe provider. Transport failures surface as a
     * 502 response (no retry); invalid requests as 400; other HTTP statuses pass through.
     */
    public ResponseEntity<String> makeHttpCall(HttpRequest httpRequest) {
        log.info("Processing HTTP client call");

        try {
            ResponseEntity<String> response = httpServiceEngine.executeRequest(httpRequest);
            log.info("Received Stripe HTTP status {}", response.getStatusCode());
            return response;
        } catch (ValidationException ex) {
            log.error("Stripe provider call failed with status {}: {}",
                    ex.getHttpStatus(), ex.getErrorMessage());
            return ResponseEntity.status(ex.getHttpStatus()).body(ex.getErrorMessage());
        }
    }
}
