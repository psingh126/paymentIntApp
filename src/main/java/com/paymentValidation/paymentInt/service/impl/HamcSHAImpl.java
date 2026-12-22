package com.paymentValidation.paymentInt.service.impl;

import com.paymentValidation.paymentInt.service.interfaces.HmacSHAService;
import org.springframework.beans.factory.annotation.Value;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class HamcSHAImpl implements HmacSHAService {

    private static final String HMAC_SHA_ALGORITHM = "HmacSHA256";
    private final byte[] secretKey;

    public HamcSHAImpl(@Value("${SECRET_KEY}") String secret) {
        if (secret.isBlank()) {
            throw new IllegalArgumentException("SECRET_KEY must not be blank");
        }
        this.secretKey = secret.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public String generateHmacSHA(String data) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance(HMAC_SHA_ALGORITHM);
            javax.crypto.spec.SecretKeySpec secretKeySpec = new javax.crypto.spec.SecretKeySpec(secretKey, HMAC_SHA_ALGORITHM);
            mac.init(secretKeySpec);
            byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            String signature = Base64.getEncoder().encodeToString(hmacBytes);
            log.info("Generated HMAC-SHA256 signature using the configured key: {}", signature);
            return signature;
        } catch (Exception e) {
            log.error("HMAC-SHA256 generation failed ({})", e.getClass().getSimpleName());
            throw new RuntimeException("Error generating HMAC SHA", e);
        }
    }

    @Override
    public boolean verifyHmacSHA(String data, String hmac) {
        String generatedHmac = generateHmacSHA(data);
        boolean verified = hmac != null && MessageDigest.isEqual(generatedHmac.getBytes(StandardCharsets.UTF_8),
                hmac.getBytes(StandardCharsets.UTF_8));
        if (verified) {
            log.info("HMAC-SHA256 signature verified: {}", hmac);
        } else {
            log.warn("HMAC-SHA256 signature verification failed");
        }
        return verified;
    }

  
}
