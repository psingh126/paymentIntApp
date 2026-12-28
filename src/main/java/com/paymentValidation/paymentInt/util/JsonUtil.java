package com.paymentValidation.paymentInt.util;

import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import java.util.LinkedHashMap;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.exception.ValidationException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
public class JsonUtil {

    private static final JsonMapper PAYMENT_MAPPER = JsonMapper.builder()
            .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .build();

    private final ObjectMapper objectMapper;

    public JsonUtil(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String paymentDetails(PaymentRequest payment) {
        return PAYMENT_MAPPER.writeValueAsString(payment);
    }

    public String canonicalPaymentJson(byte[] body) {
        PaymentRequest payment = objectMapper.readValue(body, PaymentRequest.class);
        if (payment == null) {
            throw new IllegalArgumentException("Payment request is required");
        }
        return paymentDetails(payment);
    }

    public String formattedJson(String body) {

        if (body == null || body.isBlank()) {
            throw new ValidationException(
                
               ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorCode(),
                    ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }
        try {

            LinkedHashMap<String, ?> map = objectMapper.readValue(body, LinkedHashMap.class);
            
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            log.error("Failed to format JSON", e);
            throw new ValidationException(
           
                ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorCode(),
                    ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }
    }

    public <T> T convertJsonToObject(String body, Class<T> clazz) {
        try {
            return objectMapper.readValue(body, clazz);
        } catch (Exception e) {
            log.error("Failed to convert JSON to object", e);
            throw new ValidationException(
                ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorCode(),
                    ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }
    }



    public String convertObjectToJson(Object body) {
        try {
            String json = objectMapper.writeValueAsString(body);
            log.info("Successfully converted object to JSON");
            return json;
        } catch (Exception e) {
            log.error("Failed to convert object to JSON", e);
        
            throw new ValidationException(
                ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorCode(),
                    ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }
    }
}
