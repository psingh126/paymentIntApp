package com.paymentValidation.paymentInt.constants;
import org.springframework.http.HttpStatus;

import com.paymentValidation.paymentInt.service.impl.validator.DuplicationTxnCheck;
import com.paymentValidation.paymentInt.service.interfaces.BusinessValidator;
import com.paymentValidation.paymentInt.exception.ValidationException;

public enum ValidatorRuleEnum {

    DUPLICATION_TXN_CHECK("DUPLICATION_TXN_CHECK", DuplicationTxnCheck.class);

    private final String validatorName;
    private final Class<? extends BusinessValidator> validatorClass;

    ValidatorRuleEnum(String validatorName, Class<? extends BusinessValidator> validatorClass) {
        this.validatorName = validatorName;
        this.validatorClass = validatorClass;
    }

    public String getValidatorName() {
        return validatorName;
    }

    public Class<? extends BusinessValidator> getValidatorClass() {
        return validatorClass;
    }

    public static Class<? extends BusinessValidator> getValidatorClassByName(String validatorName) {
        for (ValidatorRuleEnum rule : ValidatorRuleEnum.values()) {
            if (rule.validatorName.equals(validatorName)) {
                return rule.validatorClass;
            }
        }
        throw new ValidationException(
            ErrorCodeEnum.VALIDATOR_NOT_FOUND.getErrorCode(),
            ErrorCodeEnum.VALIDATOR_NOT_FOUND.getErrorMessage(),
            HttpStatus.INTERNAL_SERVER_ERROR);
    }

}
