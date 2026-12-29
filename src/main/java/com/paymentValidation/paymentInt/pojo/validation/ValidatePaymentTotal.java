package com.paymentValidation.paymentInt.pojo.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = PaymentTotalValidator.class)
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE})
public @interface ValidatePaymentTotal {
    String message() default "Payment total is invalid";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
