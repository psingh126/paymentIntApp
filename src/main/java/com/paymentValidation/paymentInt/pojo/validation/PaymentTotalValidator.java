package com.paymentValidation.paymentInt.pojo.validation;

import com.paymentValidation.paymentInt.pojo.validation.PaymentReq.LineItem;
import com.paymentValidation.paymentInt.pojo.validation.PaymentReq.Payment;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;

public class PaymentTotalValidator implements ConstraintValidator<ValidatePaymentTotal, Payment> {

    @Override
    public boolean isValid(Payment payment, ConstraintValidatorContext context) {
        if (payment == null) {
            return true;
        }

        Integer declaredTotal = payment.getTotalAmount();
        List<LineItem> items = payment.getLineItems();
        if (declaredTotal == null || declaredTotal <= 0 || items == null || items.isEmpty()) {
            return true;
        }

        // Let the field constraints report invalid operands, even if they run after this check.
        for (LineItem item : items) {
            if (item == null
                    || item.getQuantity() == null || item.getQuantity() <= 0
                    || item.getUnitAmount() == null || item.getUnitAmount() < 0) {
                return true;
            }
        }

        long calculatedTotal = 0;
        for (LineItem item : items) {
            calculatedTotal += (long) item.getQuantity() * item.getUnitAmount();
            // Remaining amounts are nonnegative, so the total cannot decrease.
            if (calculatedTotal > declaredTotal) {
                return rejectTotal(context);
            }
        }

        return calculatedTotal == declaredTotal || rejectTotal(context);
    }

    private boolean rejectTotal(ConstraintValidatorContext context) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("totalAmount")
                .addConstraintViolation();
        return false;
    }

}
