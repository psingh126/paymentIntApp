package com.paymentValidation.paymentInt.controller;

import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.pojo.PaymentRes;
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

        @PostMapping("/create")
        public ResponseEntity<PaymentRes> validatePayment(@RequestBody PaymentRequest paymentRequest) {
                log.info("Validating payment");
                PaymentRes result = paymentService.createPayment(paymentRequest, null);
                log.info("Created payment with id: {}", result.getId());
                return ResponseEntity.ok(result);
        }


}
