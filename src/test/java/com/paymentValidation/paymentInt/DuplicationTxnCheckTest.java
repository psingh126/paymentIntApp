package com.paymentValidation.paymentInt;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.constants.ValidatorRuleEnum;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.service.impl.validator.DuplicationTxnCheck;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DuplicationTxnCheckTest {
    @Test
    void resolvesConfiguredRuleAndRejectsRepeatedReference() throws Exception {
        assertEquals(DuplicationTxnCheck.class,
                ValidatorRuleEnum.getValidatorClassByName("DUPLICATION_TXN_CHECK"));
        var constructor = java.util.Arrays.stream(DuplicationTxnCheck.class.getDeclaredConstructors())
                .min(java.util.Comparator.comparingInt(java.lang.reflect.Constructor::getParameterCount))
                .orElseThrow();
        constructor.setAccessible(true);
        var validator = (DuplicationTxnCheck) constructor.newInstance(
                new Object[constructor.getParameterCount()]);
        var request = new PaymentRequest();
        var payment = new PaymentRequest.Payment();
        payment.setMerchantTxnRef("txn-123");
        request.setPayment(payment);

        validator.validatePayment(request);
        var error = assertThrows(ValidationException.class, () -> validator.validatePayment(request));
        assertEquals(ErrorCodeEnum.DUPLICATE_TRANSACTION.getErrorCode(), error.getErrorCode());
    }
}
