package com.paymentValidation.paymentInt.service.interfaces;

public interface HmacSHAService {

    String generateHmacSHA(String data);

    boolean verifyHmacSHA(String jsonInput, String hmac);

}
