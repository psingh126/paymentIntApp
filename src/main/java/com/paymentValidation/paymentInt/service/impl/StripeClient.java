package com.paymentValidation.paymentInt.service.impl;

import com.paymentValidation.paymentInt.dto.HttpReq;
import com.paymentValidation.paymentInt.http.HttpServiceEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StripeClient {

    private final HttpServiceEngine httpServiceEngine;

    public ResponseEntity<String> makeHttpCall(HttpReq httpRequest) {
        return httpServiceEngine.executeRequest(httpRequest.toHttpRequest());
    }
}
