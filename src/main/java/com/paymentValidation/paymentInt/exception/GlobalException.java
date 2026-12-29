package com.paymentValidation.paymentInt.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;

import org.springframework.http.converter.HttpMessageNotReadableException;

@Slf4j
@RestControllerAdvice
public class GlobalException {

    @Getter
    @AllArgsConstructor
    public static class ErrorResponse {
        private final String errorCode;
        private final String message;
        private HttpStatus httpStatus;
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(ValidationException ex) {
        log.error("Validation error occurred: {}", ex.getErrorCode());
        HttpStatus status = ex.getHttpStatus() != null ? ex.getHttpStatus() : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(
            new ErrorResponse(ex.getErrorCode(), ex.getErrorMessage(), status));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
        
        ErrorCodeEnum error = java.util.Arrays.stream(ErrorCodeEnum.values())
            .filter(value -> value.name().equals("INVALID_REQUEST_FIELDS"))
            .findFirst()
            .orElse(ErrorCodeEnum.values()[0]);
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .distinct()
                .sorted()
                .collect(Collectors.joining("; "));
        String message = details.isEmpty() ? error.getErrorMessage() : error.getErrorMessage() + " " + details;
        return ResponseEntity.badRequest().body(new ErrorResponse(error.getErrorCode(), message, HttpStatus.BAD_REQUEST));
      
    }


    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<String> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        log.error("HTTP message not readable: {}", ex.getMessage());
        return ResponseEntity.badRequest().body(ErrorCodeEnum.INVALID_JSON_BODY.getErrorMessage());
    }


        @ExceptionHandler(Exception.class)
        public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
            log.error("An unexpected error occurred: {}", ex.getMessage());

            ErrorResponse errorResponse = new ErrorResponse(
                 
                 ErrorCodeEnum.GENERIC_ERROR.getErrorCode(),
                 ErrorCodeEnum.GENERIC_ERROR.getErrorMessage(),
                 HttpStatus.INTERNAL_SERVER_ERROR);
              
                
                
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }





}
