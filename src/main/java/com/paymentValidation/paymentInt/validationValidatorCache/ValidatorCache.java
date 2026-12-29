package com.paymentValidation.paymentInt.validationValidatorCache;

import java.util.List;
import java.util.Map;

public interface ValidatorCache {

    List<String> getValidatorRules();

    Map<String, String> getValidatorParams(String validatorName);

}
