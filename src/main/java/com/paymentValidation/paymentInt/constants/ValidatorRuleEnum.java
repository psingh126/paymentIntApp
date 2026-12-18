package com.paymentValidation.paymentInt.constants;

import com.paymentValidation.paymentInt.service.impl.validator.DuplicationTxnCheck;
import com.paymentValidation.paymentInt.service.interfaces.BusinessValidator;
import com.paymentValidation.paymentInt.exception.ValidationException;

public enum ValidatorRuleEnum {

    CHECK1("DUPLICATION_TXN_RULE", DuplicationTxnCheck.class);

    private final String ruleName;
    private final Class<? extends BusinessValidator> validatorClass;

    ValidatorRuleEnum(String ruleName, Class<? extends BusinessValidator> validatorClass) {
        this.ruleName = ruleName;
        this.validatorClass = validatorClass;
    }

    public static Class<? extends BusinessValidator> getValidatorClassByName(String ruleName) {
        return fromRuleName(ruleName).getValidatorClass();
    }

    public static ValidatorRuleEnum fromRuleName(String rule) {
        String name = rule.trim();
        for (ValidatorRuleEnum validator : values()) {
            if (validator.ruleName.equals(name) || validator.name().equals(name)) {
                return validator;
            }
        }
        throw new ValidationException(ErrorCodeEnum.VALIDATOR_NOT_FOUND, null);
    }

    public String getRuleName() {
        return ruleName;
    }

    public Class<? extends BusinessValidator> getValidatorClass() {
        return validatorClass;
    }

}
