package com.paymentValidation.paymentInt.service.interfaces;

import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.pojo.PaymentRes;


public interface PaymentService {

    PaymentRes createPayment(PaymentRequest request, String paymentDetails);

}
