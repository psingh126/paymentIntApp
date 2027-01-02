package com.paymentValidation.paymentInt.controller;

import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.pojo.PaymentRes;

import com.paymentValidation.paymentInt.service.interfaces.PaymentService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RequestMapping("/v1/payments")
//@SecurityRequirement(name = "HMAC")
@RestController
@Slf4j  
public class PaymentController {


    private final PaymentService paymentServiceRef;

    public PaymentController(PaymentService paymentService) {
        this.paymentServiceRef = paymentService;
    }

    @PostMapping("/create")
    public PaymentRes createPayment(@Valid @RequestBody PaymentRequest paymentDetails) {

        

        log.info("Received payment request with details: {}", paymentDetails);

        PaymentRes response = paymentServiceRef.createPayment(paymentDetails);

        log.info("Payment response: {}", response);
        return response;
    }

//     @GetMapping("/{id}")
//     public String getPayment(@PathVariable("id") String paymentId) {
//         log.info("Received request to get payment with ID: {}", paymentId);

//         // Implement the logic to retrieve the payment details by ID
//         String response = "Payment details for ID: " + paymentId;

//         log.info("Payment response: {}", response);
//         return response;
// }
}
