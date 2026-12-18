package com.paymentValidation.paymentInt.util;

import java.util.LinkedHashMap;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.exception.ValidationException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
public class JsonUtil {

    private final ObjectMapper objectMapper;

    public JsonUtil(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String formattedJson(String body) {

        if (body == null || body.isBlank()) {
            throw new ValidationException(ErrorCodeEnum.EMPTY_REQUEST_BODY, null);
        }
        try {

            LinkedHashMap<String, ?> map = objectMapper.readValue(body, LinkedHashMap.class);
            
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            log.error("Failed to format JSON", e);
            throw new ValidationException(
            ErrorCodeEnum.JSON_SERIALIZATION_FAILED, e);
        }
    }



    public String convertObjectToJson(Object body) {
        try {
            String json = objectMapper.writeValueAsString(body);
            log.info("Successfully converted object to JSON");
            return json;
        } catch (Exception e) {
            log.error("Failed to convert object to JSON", e);
        
            throw new ValidationException(ErrorCodeEnum.JSON_SERIALIZATION_FAILED, e);
        }
    }
}
