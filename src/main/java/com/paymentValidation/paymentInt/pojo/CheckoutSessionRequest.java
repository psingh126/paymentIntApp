package com.paymentValidation.paymentInt.pojo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.hibernate.validator.constraints.URL;

import java.util.List;

@Data
public class CheckoutSessionRequest {

    @NotBlank
    @URL(regexp = "(?i)https?://.*")
    private String cancelUrl;

    @NotBlank
    @URL(regexp = "(?i)https?://.*")
    private String successUrl;

    @NotNull
    @Size(min = 1, max = 100)
    private List<@NotNull @Valid LineItem> lineItems;

    public static class LineItem extends PaymentRequest.LineItem {
    }
}
