package com.paymentValidation.paymentInt.exception;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;

public class ValidationException extends RuntimeException {
    private final String errorCode;

    public ValidationException(ErrorCodeEnum error, Throwable cause) {
        super(error.getMessage(), cause);
        this.errorCode = error.getCode();
    }

    public String getErrorCode() {
        return errorCode;
    }
}
