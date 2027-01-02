package com.paymentValidation.paymentInt.stripeProvider;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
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

    /**
     * Accepts both flat provider errors (errorCode/errorMessage) and Stripe's
     * nested
     * {"error": {"code": ..., "message": ...}} format.
     */
    public void setError(JsonNode errorNode) {
        if (errorNode != null && errorNode.isObject()) {
            if (errorNode.hasNonNull("code")) {
                this.errorCode = errorNode.get("code").asText();
            }
            if (errorNode.hasNonNull("message")) {
                this.errorMessage = errorNode.get("message").asText();
            }
        }
    }
}
