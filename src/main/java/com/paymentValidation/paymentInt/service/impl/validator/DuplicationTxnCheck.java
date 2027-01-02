package com.paymentValidation.paymentInt.service.impl.validator;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.entity.MerchantPaymentRequestEntity;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.repository.MerchantPaymentReqRepo;
import com.paymentValidation.paymentInt.service.interfaces.BusinessValidator;
import com.paymentValidation.paymentInt.util.JsonUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class DuplicationTxnCheck implements BusinessValidator {

    private final MerchantPaymentReqRepo merchantReqRepo;
    private final JsonUtil jsonUtil;

    @Override
    public void validatePayment(PaymentRequest req) {
        if (req == null || req.getPayment() == null || req.getUser() == null
                || !StringUtils.hasText(req.getPayment().getMerchantTxnRef())) {
            ErrorCodeEnum error = ErrorCodeEnum.INVALID_REQUEST_FIELDS;
            throw new ValidationException(error.getErrorCode(), error.getErrorMessage(), HttpStatus.BAD_REQUEST);
        }

        MerchantPaymentRequestEntity entity = new MerchantPaymentRequestEntity();

        entity.setEndUserId(req.getUser().getEndUserId());
        entity.setMerchantTxnReference(req.getPayment().getMerchantTxnRef());
        entity.setTransactionRequest(jsonUtil.convertObjectToJson(req));

        try {
            MerchantPaymentRequestEntity savedEntity = merchantReqRepo.save(entity);
            log.info("Saved entity: {}", savedEntity);
        } catch (DataIntegrityViolationException ex) {
            log.error("Duplicate transaction detected for merchantTxnReference: {}. Error: {}",
                    req.getPayment().getMerchantTxnRef(), ex.getMessage(), ex);
            throw new ValidationException(
                    ErrorCodeEnum.DUPLICATE_TRANSACTION.getErrorCode(),
                    ErrorCodeEnum.DUPLICATE_TRANSACTION.getErrorMessage(),
                    HttpStatus.CONFLICT);
        }
    }
}
