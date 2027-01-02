package com.paymentValidation.paymentInt.service.interfaces;

public interface HmacSHAService {

    String generateSignature(String jsonInput);

    void verifySignature(String jsonInput, String incomingHmacSignature);

}
