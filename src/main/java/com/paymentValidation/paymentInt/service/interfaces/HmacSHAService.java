package com.paymentValidation.paymentInt.service.interfaces;

public interface HmacSHAService {

    /** Signs a raw payment request body for the HMAC-Signature header. */
    String generateHmacSignature(String requestBody);

    /** Signs the exact UTF-8 input, which must already be canonical for payment requests. */
    String generateSignature(String jsonInput);

    void verifySignature(String jsonInput, String incomingHmacSignature);

}
