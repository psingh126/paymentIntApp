package com.paymentValidation.paymentInt.service.interfaces;

import com.paymentValidation.paymentInt.pojo.PaymentRequest;


public interface PaymentService {

    String createPayment(PaymentRequest request, String paymentDetails);

    



}
