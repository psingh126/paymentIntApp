package com.paymentValidation.paymentInt.service.interfaces;

public interface HmacSHAService {

    String generateHmacSHA(String jsonInput);

    boolean verifyHmacSHA(String jsonInput, String hmac);

}
