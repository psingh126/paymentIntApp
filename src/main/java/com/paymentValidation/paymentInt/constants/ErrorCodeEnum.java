package com.paymentValidation.paymentInt.constants;

import lombok.Getter;

@Getter
public enum ErrorCodeEnum {

    GENERIC_ERROR("10000", "Something went wrong. Please try again later."),
    INVALID_FIRST_NAME("10001", "Invalid First name. Contains 'TEMP'"),
    VALIDATOR_NOT_FOUND("10002", "No validator found for the configured validator name."),
    EMPTY_REQUEST_BODY("10003", "Request body cannot be null or empty."),
    INVALID_JSON_BODY("10004", "Request body must be a valid JSON object."),
    JSON_SERIALIZATION_FAILED("10005", "Failed to convert error response to JSON."),
    HMAC_GENERATION_FAILED("10006", "Failed to generate HMAC-SHA256 signature."),
    MISSING_HMAC_SIGNATURE("10007", "Incoming HMAC signature cannot be null or empty."),
    HMAC_SIGNATURE_MISMATCH("10008", "HMAC signature mismatch. Payment request is invalid."),
    HMAC_VERIFICATION_FAILED("10009", "Failed to verify HMAC-SHA256 signature."),
    DUPLICATE_TRANSACTION("10010", "Duplicate transaction. This payment request has already been submitted."),
    INVALID_HTTP_REQUEST("10011", "A valid HTTP request with a method and an HTTP or HTTPS URL is required."),
    HTTP_REQUEST_FAILED("10012", "Unable to obtain a response from the upstream service."), 
    INVALID_CHECKOUT_SESSION_RESPONSE("10013", "Invalid checkout session response."),
    INVALID_REQUEST_FIELDS("10014", "Invalid request fields."),
    HTTP_SERVICE_ERROR("10015", "HTTP service error."),
    INVALID_CREATE_SESSION_RESPONSE("10016", "Invalid create session response."),
    STRIPE_INVALID_SIGNATURE("10017", "Invalid Stripe webhook signature.");

    private final String errorCode;
    private final String errorMessage;

    ErrorCodeEnum(String errorCode, String errorMessage) {
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }
}
