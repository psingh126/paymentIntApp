package com.paymentValidation.paymentInt.stripeProvider;

import com.fasterxml.jackson.annotation.JsonSetter;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErrorResponse {

    private String errorCode;
    private String errorMessage;

    @JsonSetter("error")
    public void setStripeError(StripeError error) {
        if (error != null) {
            errorCode = error.code();
            errorMessage = error.message();
        }
    }

    public record StripeError(String code, String message) {}
}
