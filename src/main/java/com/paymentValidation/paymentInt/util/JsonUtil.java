package com.paymentValidation.paymentInt.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.exception.ValidationException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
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
            throw new ValidationException(
                    ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorCode(),
                    ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }
       
        try {
            // Parse JSON, then canonicalize: keys sorted lexicographically (recursively),
            // nulls omitted, no whitespace. This must match the canonical form the client
            // signs (e.g. PaymentRequest.toCanonicalJson()) so signatures are comparable
            // regardless of the key order or formatting used in the raw request body.
            Object parsed = objectMapper.readValue(body, Object.class);
            return objectMapper.writeValueAsString(canonicalize(parsed));
        } catch (Exception e) {
            log.error("Error while formatting JSON body: {}", e.getMessage(), e);
            throw new ValidationException(
                    ErrorCodeEnum.INVALID_JSON_BODY.getErrorCode(),
                    ErrorCodeEnum.INVALID_JSON_BODY.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }
    }

    private static Object canonicalize(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> sorted = new TreeMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                Object child = canonicalize(entry.getValue());
                if (child != null) { // omit null fields
                    sorted.put(String.valueOf(entry.getKey()), child);
                }
            }
            return sorted;
        }
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>(list.size());
            for (Object item : list) {
                // Keep positional order; a missing/null entry stays in place so array
                // indices remain meaningful. Only object-level nulls are stripped.
                result.add(canonicalize(item));
            }
            return result;
        }
        return value;
    }

    public String convertObjectToJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (Exception e) {
            log.error("Error while converting object to JSON: {}", e.getMessage(), e);
            throw new ValidationException(
                    ErrorCodeEnum.JSON_SERIALIZATION_FAILED.getErrorCode(),
                    ErrorCodeEnum.JSON_SERIALIZATION_FAILED.getErrorMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public <T> T convertJsonToObject(String jsonBody, Class<T> targetClass) {
        if (jsonBody == null || jsonBody.isBlank()) {
            throw new ValidationException(
                    ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorCode(),
                    ErrorCodeEnum.EMPTY_REQUEST_BODY.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }

        try {
            return objectMapper.readValue(jsonBody, targetClass);
        } catch (Exception e) {
            log.error("Error while converting JSON to object: {}", e.getMessage(), e);
            throw new ValidationException(
                    ErrorCodeEnum.INVALID_JSON_BODY.getErrorCode(),
                    ErrorCodeEnum.INVALID_JSON_BODY.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }
    }
}
