package com.paymentValidation.paymentInt.service.impl.validator;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.entity.MerchantPaymentRequestEntity;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.repository.MerchantPaymentReqRepo;
import com.paymentValidation.paymentInt.service.interfaces.BusinessValidator;
import com.paymentValidation.paymentInt.util.JsonUtil;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;

@Service
@Slf4j
public class DuplicationTxnCheck implements BusinessValidator {

    @Autowired(required = false)
    private MerchantPaymentReqRepo merchantPaymentReqRepo;

    @Autowired(required = false)
    private JsonUtil jsonUtil;

    // Fallback duplicate tracking used when persistence is not available.
    private final Set<String> seenReferences = ConcurrentHashMap.newKeySet();

    @Override
    public void validatePayment(PaymentRequest req) {
        log.info("validate method called req: {}", req);
        log.info("Checking for duplicate transaction with merchantReqRepo: {}",
                merchantPaymentReqRepo);

        String merchantTxnRef = req.getPayment() != null ? req.getPayment().getMerchantTxnRef() : null;
        String endUserId = req.getUser() != null ? req.getUser().getEndUserId() : null;

        if (merchantTxnRef == null || merchantTxnRef.isBlank()) {
            log.error("Missing merchantTxnRef in payment request");
            throw new ValidationException(
                    ErrorCodeEnum.INVALID_REQUEST_FIELDS.getErrorCode(),
                    ErrorCodeEnum.INVALID_REQUEST_FIELDS.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }

        if (merchantPaymentReqRepo != null) {
            MerchantPaymentRequestEntity entity = new MerchantPaymentRequestEntity();
            entity.setEndUserId(endUserId);
            entity.setMerchantTxnReference(merchantTxnRef);
            entity.setTransactionRequest(jsonUtil != null ? jsonUtil.convertObjectToJson(req) : null);

            try {
                MerchantPaymentRequestEntity savedEntity = merchantPaymentReqRepo.save(entity);
                log.info("Saved entity: {}", savedEntity);
            } catch (DataIntegrityViolationException ex) {
                log.error("Duplicate transaction detected for merchantTxnReference: {}. Error: {}",
                        merchantTxnRef, ex.getMessage(), ex);
                throw duplicateException();
            }
        } else {
            if (!seenReferences.add(String.valueOf(merchantTxnRef))) {
                log.error("Duplicate transaction detected for merchantTxnReference: {}", merchantTxnRef);
                throw duplicateException();
            }
        }
    }

    private ValidationException duplicateException() {
        return new ValidationException(
                ErrorCodeEnum.DUPLICATE_TRANSACTION.getErrorCode(),
                ErrorCodeEnum.DUPLICATE_TRANSACTION.getErrorMessage(),
                HttpStatus.CONFLICT);
    }
}
