package com.paymentValidation.paymentInt.service.impl;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.service.interfaces.HmacSHAService;
import com.paymentValidation.paymentInt.util.JsonUtil;
import com.paymentValidation.paymentInt.constants.Constant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.security.MessageDigest;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class HmacSHAImpl implements HmacSHAService {

    private final String secretKey;
    private final JsonUtil jsonUtil;

    public HmacSHAImpl(@Value("${secret-key}") String secretKey, JsonUtil jsonUtil) {
        this.secretKey = secretKey;
        this.jsonUtil = jsonUtil;
    }

    @Override
    public String generateHmacSignature(String requestBody) {
        return generateSignature(jsonUtil.formattedJson(requestBody));
    }

    @Override
    public String generateSignature(String jsonInput) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), Constant.HmacSHA256);

            Mac mac = Mac.getInstance(Constant.HmacSHA256);
            mac.init(keySpec);

            byte[] signatureBytes = mac.doFinal(jsonInput.getBytes(StandardCharsets.UTF_8));

            // Base64 of the raw 32-byte HMAC-SHA256 digest -> 44 characters.
            // Never log the signature (even at DEBUG on success) or the payload.
            return Base64.getEncoder().encodeToString(signatureBytes);

        } catch (Exception e) {
            log.error("Error generating HMAC-SHA256 signature", e);
            throw new ValidationException(
                    ErrorCodeEnum.HMAC_GENERATION_FAILED.getErrorCode(),
                    ErrorCodeEnum.HMAC_GENERATION_FAILED.getErrorMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public void verifySignature(String jsonInput, String incomingHmacSignature) {
        if (incomingHmacSignature == null || incomingHmacSignature.isBlank()) {
            log.error("Incoming HMAC signature is null or empty");
            throw new ValidationException(
                    ErrorCodeEnum.MISSING_HMAC_SIGNATURE.getErrorCode(),
                    ErrorCodeEnum.MISSING_HMAC_SIGNATURE.getErrorMessage(),
                    HttpStatus.UNAUTHORIZED);
        }

        try {
            String expectedSignature = generateSignature(jsonInput);

            // Constant-time comparison to avoid timing attacks.
            boolean isValid = MessageDigest.isEqual(
                    expectedSignature.getBytes(StandardCharsets.UTF_8),
                    incomingHmacSignature.getBytes(StandardCharsets.UTF_8));

            if (!isValid) {
                log.info("HMAC signature verification failed");
                log.debug("Expected HMAC signature: {}", expectedSignature);
                log.debug("Incoming HMAC signature: {}", incomingHmacSignature);
                throw new ValidationException(
                        ErrorCodeEnum.HMAC_SIGNATURE_MISMATCH.getErrorCode(),
                        ErrorCodeEnum.HMAC_SIGNATURE_MISMATCH.getErrorMessage(),
                        HttpStatus.UNAUTHORIZED);
            }

            log.info("HMAC signature verification succeeded");
        } catch (ValidationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error verifying HMAC-SHA256 signature", e);
            throw new ValidationException(
                    ErrorCodeEnum.HMAC_VERIFICATION_FAILED.getErrorCode(),
                    ErrorCodeEnum.HMAC_VERIFICATION_FAILED.getErrorMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
