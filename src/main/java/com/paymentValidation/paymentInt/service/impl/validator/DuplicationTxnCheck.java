package com.paymentValidation.paymentInt.service.impl.validator;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.service.interfaces.BusinessValidator;

@Component
public class DuplicationTxnCheck implements BusinessValidator {

    private final Set<String> submittedReferences = ConcurrentHashMap.newKeySet();

    @Override
    public void validatePayment(PaymentRequest request) {
        String reference = request == null || request.getPayment() == null
                ? null : request.getPayment().getMerchantTxnRef();
        if (reference == null || reference.isBlank()) {
            throw new ValidationException(

                ErrorCodeEnum.GENERIC_ERROR.getErrorCode(),
                ErrorCodeEnum.GENERIC_ERROR.getErrorMessage(),
                null);
            
                
        
        }
        if (!submittedReferences.add(reference)) {
            throw new ValidationException(
                ErrorCodeEnum.DUPLICATE_TRANSACTION.getErrorCode(),
                ErrorCodeEnum.DUPLICATE_TRANSACTION.getErrorMessage(),
                null);
        }
    }
}
