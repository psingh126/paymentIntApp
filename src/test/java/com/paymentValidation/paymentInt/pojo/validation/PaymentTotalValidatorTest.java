package com.paymentValidation.paymentInt.pojo.validation;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentTotalValidatorTest {
    @Test
    void reportsMismatchedTotalsOnTotalAmount() {
        var item = new PaymentReq.LineItem();
        item.setQuantity(2);
        item.setUnitAmount(500);
        var payment = new PaymentReq.Payment();
        payment.setLineItems(List.of(item));

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (int total : List.of(999, 1000, 1001)) {
                payment.setTotalAmount(total);
                var paths = validator.validate(payment).stream()
                        .filter(v -> v.getConstraintDescriptor().getAnnotation() instanceof ValidatePaymentTotal)
                        .map(v -> v.getPropertyPath().toString())
                        .toList();
                assertEquals(total == 1000 ? List.of() : List.of("totalAmount"), paths);
            }
        }
    }
}
