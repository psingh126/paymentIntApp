package com.paymentValidation.paymentInt.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.stripe.exception.SignatureVerificationException;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import lombok.extern.slf4j.Slf4j;

import com.paymentValidation.paymentInt.service.interfaces.StripeWebhookService;


@RequestMapping("/webhook")
@RestController
@Slf4j
@RequiredArgsConstructor
public class StripeWebhookController {

  
  private final StripeWebhookService stripeWebhookService;

 

  @PostMapping("/stripe")
    public String handleWebhook(@RequestBody String requestBody, @RequestHeader("Stripe-Signature") String stripeSignature) {
        log.info("StripeWebhookController: Payload length: {}", requestBody.length());
        return stripeWebhookService.handleWebhook(requestBody, stripeSignature);
    }


}
