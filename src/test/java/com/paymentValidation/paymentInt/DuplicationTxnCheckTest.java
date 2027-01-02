package com.paymentValidation.paymentInt;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.constants.ValidatorRuleEnum;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.repository.MerchantPaymentReqRepo;
import com.paymentValidation.paymentInt.service.impl.validator.DuplicationTxnCheck;
import com.paymentValidation.paymentInt.util.JsonUtil;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DuplicationTxnCheckTest {
    @Test
    void resolvesConfiguredRuleAndRejectsRepeatedReference() {
        assertEquals(DuplicationTxnCheck.class,
                ValidatorRuleEnum.getValidatorClassByName("DUPLICATION_TXN_RULE"));
        var repo = mock(MerchantPaymentReqRepo.class);
        when(repo.save(any())).thenAnswer(call -> call.getArgument(0))
                .thenThrow(new DataIntegrityViolationException("duplicate merchant reference"));
        var validator = new DuplicationTxnCheck(repo, new JsonUtil(new JsonMapper()));
        var request = new PaymentRequest();
        var user = new PaymentRequest.User();
        user.setEndUserId("user1");
        request.setUser(user);
        var payment = new PaymentRequest.Payment();
        payment.setMerchantTxnRef("txn-123");
        request.setPayment(payment);

        validator.validatePayment(request);
        var error = assertThrows(ValidationException.class, () -> validator.validatePayment(request));
        assertEquals(ErrorCodeEnum.DUPLICATE_TRANSACTION.getErrorCode(), error.getErrorCode());
    }
}
