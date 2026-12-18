package com.paymentValidation.paymentInt.service.impl;

import java.util.Base64;

import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class HamcSHAImpl {

    private static final String HMAC_SHA_ALGORITHM = "HmacSHA256";
    private static final String SECRET_KEY = "SECRET_KEY";

    public String generateHmacSHA(String data) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance(HMAC_SHA_ALGORITHM);
            javax.crypto.spec.SecretKeySpec secretKeySpec = new javax.crypto.spec.SecretKeySpec(SECRET_KEY.getBytes(), HMAC_SHA_ALGORITHM);
            mac.init(secretKeySpec);
            byte[] hmacBytes = mac.doFinal(data.getBytes());
            return Base64.getEncoder().encodeToString(hmacBytes);
        } catch (Exception e) {
            log.error("Error generating HMAC SHA: {}", e.getMessage());
            throw new RuntimeException("Error generating HMAC SHA", e);
        }
    }

    public boolean verifyHmacSHA(String jsonInput, String hmac) {
        String generatedHmac = generateHmacSHA(jsonInput);
        return generatedHmac.equals(hmac);
    }

  
}
