package com.paymentValidation.paymentInt.constants;
import org.springframework.http.HttpStatus;

import com.paymentValidation.paymentInt.service.impl.validator.DuplicationTxnCheck;
import com.paymentValidation.paymentInt.service.interfaces.BusinessValidator;
import com.paymentValidation.paymentInt.exception.ValidationException;

public enum ValidatorRuleEnum {

    DUPLICATION_TXN_RULE(DuplicationTxnCheck.class);

    private final Class<? extends BusinessValidator> validatorClass;

    ValidatorRuleEnum(Class<? extends BusinessValidator> validatorClass) {
        this.validatorClass = validatorClass;
    }

    public String getValidatorName() {
        return name();
    }

    public Class<? extends BusinessValidator> getValidatorClass() {
        return validatorClass;
    }

    public static Class<? extends BusinessValidator> getValidatorClassByName(String validatorName) {
        for (ValidatorRuleEnum rule : ValidatorRuleEnum.values()) {
            if (rule.name().equals(validatorName)) {
                return rule.validatorClass;
            }
        }
        throw new ValidationException(
            ErrorCodeEnum.VALIDATOR_NOT_FOUND.getErrorCode(),
            ErrorCodeEnum.VALIDATOR_NOT_FOUND.getErrorMessage(),
            HttpStatus.INTERNAL_SERVER_ERROR);
    }

}
