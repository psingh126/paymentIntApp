package com.paymentValidation.paymentInt.controller;

import com.paymentValidation.paymentInt.pojo.CheckoutSessionRequest;
import com.paymentValidation.paymentInt.pojo.CheckoutSessionRes;
import com.paymentValidation.paymentInt.service.interfaces.CheckoutSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/checkout/sessions")
@RequiredArgsConstructor
public class CheckoutSessionController {

    private final CheckoutSessionService checkoutSessionService;

    @PostMapping
    public ResponseEntity<CheckoutSessionRes> createSession(@Valid @RequestBody CheckoutSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(checkoutSessionService.createSession(request));
    }
}
