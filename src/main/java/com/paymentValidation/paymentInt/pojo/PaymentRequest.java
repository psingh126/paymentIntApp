package com.paymentValidation.paymentInt.pojo;

import com.paymentValidation.paymentInt.pojo.validation.ValidatePaymentTotal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import lombok.Data;

import org.hibernate.validator.constraints.URL;

import java.util.List;

@Data
public class PaymentRequest {



    private static final String CURRENCY_CODE = "[A-Za-z]{3}";
    private static final String PERSON_NAME = "(?U)(?=.*\\S)[^\\p{Cc}]+";
    private static final String REDIRECT_URL = "(?i)https?://[^/?#\\s@]+(?:[/?#][^\\s]*)?";

    @NotNull
    @Valid
    private User user;

    @NotNull
    @Valid
    private Payment payment;

    @Data
    public static class User {
        @NotBlank
        @Size(max = 100)
        private String endUserId;

        @Size(max = 100)
        @Pattern(regexp = PERSON_NAME, message = "must not be blank or contain control characters")
        private String firstName;

        @Size(max = 100)
        @Pattern(regexp = PERSON_NAME, message = "must not be blank or contain control characters")
        private String lastName;

        @Email
        @Size(min = 1, max = 254)
        private String email;

        @Pattern(regexp = "\\+[1-9][0-9]{1,14}", message = "must be an international phone number in E.164 format")
        private String phone;

        @Pattern(regexp = "[A-Za-z]{2}", message = "must be a two-letter country code")
        private String country;

        @Size(max = 35)
        @Pattern(regexp = "[A-Za-z]{2,8}(?:[-_][A-Za-z0-9]{1,8})*", message = "must be a locale such as en-US or en_US")
        private String locale;
    }

    @Data
    @ValidatePaymentTotal
    public static class Payment {
        @NotNull
        @Positive
        private Integer totalAmount;

        @NotNull
        @Pattern(regexp = CURRENCY_CODE, message = "must be a three-letter currency code")
        private String currency;

        @NotNull
        @Pattern(regexp = "SALE", message = "must be SALE")
        private String paymentType;

        @NotNull
        @Pattern(regexp = "APM", message = "must be APM")
        private String paymentMethod;

        @NotNull
        @Pattern(regexp = "STRIPE", message = "must be STRIPE")
        private String provider;

        @NotBlank
        @Size(max = 100)
        private String merchantTxnRef;

        @NotBlank
        @Size(max = 2048)
        @URL(regexp = REDIRECT_URL, message = "must be an absolute HTTP or HTTPS URL")
        private String cancelUrl;

        @NotBlank
        @Size(max = 2048)
        @URL(regexp = REDIRECT_URL, message = "must be an absolute HTTP or HTTPS URL")
        private String successUrl;

        @NotNull
        @Size(min = 1, max = 100)
        private List<@NotNull @Valid LineItem> lineItems;
    }

    @Data
    public static class LineItem {
        @NotNull
        @Positive
        private Integer quantity;

        @NotNull
        @Pattern(regexp = CURRENCY_CODE, message = "must be a three-letter currency code")
        private String currency;

        @NotBlank
        @Size(max = 250)
        private String productName;

        @NotNull
        @PositiveOrZero
        private Integer unitAmount;
    }

    /**
     * Canonical JSON: keys sorted lexicographically, no whitespace, nulls omitted.
     * Stable across JVM runs — suitable for signing or hashing.
     */

    }

