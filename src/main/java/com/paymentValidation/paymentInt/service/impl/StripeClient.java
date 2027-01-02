package com.paymentValidation.paymentInt.service.impl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.paymentValidation.paymentInt.http.HttpServiceEngine;


@Slf4j
@Service
@RequiredArgsConstructor
public class StripeClient {

    private final HttpServiceEngine httpServiceEngine;

    @Value("${stripe.secret-key}")
    private String stripeApiKey;

    public ResponseEntity<String> makeHttpCall(HttpRequest httpRequest) {
        log.info("StripeClient: Processing HTTP client call");

        ResponseEntity<String> response = httpServiceEngine.restClient
                .method(httpRequest.getMethod())
                .uri(httpRequest.getURI())
                .headers(headers -> {
                    headers.addAll(httpRequest.getHeaders());
                    headers.setBasicAuth(stripeApiKey, "");
                })
                .retrieve()
                .toEntity(String.class);

        log.info("StripeClient: Response - {}", response.getBody());
        return response;
    }

}
