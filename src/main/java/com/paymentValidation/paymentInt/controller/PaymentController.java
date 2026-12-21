package com.paymentValidation.paymentInt.controller;

import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.service.interfaces.PaymentService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequestMapping("/v1/payments")
@RestController
public class PaymentController {

        private final PaymentService paymentService;

        public PaymentController(PaymentService paymentService) {
                this.paymentService = paymentService;
        }

        @PostMapping("/validate")
        public ResponseEntity<String> validatePayment(@RequestBody PaymentRequest paymentRequest) {
                log.info("Validating payment: {}", paymentRequest);
                String result = paymentService.createPayment(paymentRequest, null);
                log.info("Payment validation result: {}", result);
                return ResponseEntity.ok(result);   
        }


}
