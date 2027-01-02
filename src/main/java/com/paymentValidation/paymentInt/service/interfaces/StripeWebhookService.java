package com.paymentValidation.paymentInt.service.interfaces;

public interface StripeWebhookService {

    String handleWebhook(String requestBody, String stripeSignature);

}
