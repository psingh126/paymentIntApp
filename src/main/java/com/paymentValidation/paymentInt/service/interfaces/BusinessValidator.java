package com.paymentValidation.paymentInt.service.interfaces;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;


public interface BusinessValidator {

     void validatePayment(PaymentRequest paymentDetails);

   

}
