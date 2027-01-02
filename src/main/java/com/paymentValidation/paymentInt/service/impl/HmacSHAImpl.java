package com.paymentValidation.paymentInt.service.impl;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.service.interfaces.HmacSHAService;
import com.paymentValidation.paymentInt.constants.Constant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class HmacSHAImpl implements HmacSHAService {

    @Value("${HMAC_SECRET_KEY}")
    public String secretKey;


    @Override
    public String generateSignature(String jsonInput) {
        log.info("Generating HMAC-SHA256 signature for input: {}",
                jsonInput);

        try {
            // Create a SecretKeySpec object from the secret key
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), Constant.HmacSHA256);

            // Initialize the HMAC-SHA256 Mac instance
            Mac mac = Mac.getInstance(Constant.HmacSHA256);
            mac.init(keySpec);

            // Compute the HMAC-SHA256 signature
            byte[] signatureBytes = mac.doFinal(jsonInput.getBytes(StandardCharsets.UTF_8));

            // Encode the signature in Base64
            String hmacSignature = Base64.getEncoder().encodeToString(signatureBytes);
            log.info("Generated HMAC-SHA256 signature: {}", hmacSignature);

            return hmacSignature;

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
           log.info("Verifying HMAC-SHA256 signature for input: {}", jsonInput);

        if (incomingHmacSignature == null || incomingHmacSignature.isBlank()) {
            log.error("Incoming HMAC signature is null or empty");
            throw new ValidationException(
                    ErrorCodeEnum.MISSING_HMAC_SIGNATURE.getErrorCode(),
                    ErrorCodeEnum.MISSING_HMAC_SIGNATURE.getErrorMessage(),
                    HttpStatus.UNAUTHORIZED);
        }
        
        try {

            // Generate the expected signature using the same algorithm
            String expectedSignature = generateSignature(jsonInput);
            
            // Compare with incoming signature
            boolean isValid = expectedSignature.equals(incomingHmacSignature);
            log.info("Signature verification result: {}", isValid);

            if (!isValid) { 
                log.error("HMAC signature mismatch. Expected: {}, Incoming: {}", expectedSignature, incomingHmacSignature);
                throw new ValidationException(
                        ErrorCodeEnum.HMAC_SIGNATURE_MISMATCH.getErrorCode(),
                        ErrorCodeEnum.HMAC_SIGNATURE_MISMATCH.getErrorMessage(),
                        HttpStatus.UNAUTHORIZED);
            }
            
            log.info("HMAC signature verification successful.");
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
    


