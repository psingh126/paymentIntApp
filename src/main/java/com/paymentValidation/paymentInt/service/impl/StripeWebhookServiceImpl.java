package com.paymentValidation.paymentInt.service.impl;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import java.util.Arrays;
import java.util.List;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.service.interfaces.StripeWebhookService;
import com.paymentValidation.paymentInt.stripeWebhookProcessAsync.StripeWebhookProcessAsync;
import com.stripe.model.Event;
import com.stripe.net.Webhook;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@RequiredArgsConstructor
@Service
@Slf4j
public class StripeWebhookServiceImpl implements StripeWebhookService {

     private static final List<String> SUCCESSFUL_CHECKOUT_EVENT_TYPES = Arrays.asList(
            "checkout.session.completed",
            "checkout.session.async_payment_succeeded");

    @Value("${stripe-webhook-secret}")
    private String webhookSecret;

    private final StripeWebhookProcessAsync stripeWebhookProcessAsync;

    @Override
    public String handleWebhook(String requestBody, String stripeSignature) {
        log.info("StripeWebhookService: Stripe Signature: {}", stripeSignature);

        Event event = null;

        try {
            event = Webhook.constructEvent(
                    requestBody, stripeSignature, webhookSecret);
        } catch (Exception e) {
            log.error("StripeWebhookService: Invalid Stripe webhook signature. Error: {}", e.getMessage());
            throw new ValidationException(
                    ErrorCodeEnum.STRIPE_INVALID_SIGNATURE.getErrorCode(),
                    ErrorCodeEnum.STRIPE_INVALID_SIGNATURE.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }

        log.info("StripeWebhookService: Successfully verified Stripe webhook signature. Event ID: {}, Type: {}",
                event.getId(), event.getType());

        // event type check
        if (!SUCCESSFUL_CHECKOUT_EVENT_TYPES.contains(event.getType())) {
            log.info("StripeWebhookService: Ignoring webhook event with type: {}", event.getType());
            return "";
        }

        log.info("StripeWebhookService: Considering event for further Processing webhook event with type: {}",
                event.getType());

        // NEXT Process
        stripeWebhookProcessAsync.processEventAsync(event);
       
        log.info("StripeWebhookService: Asynchronous processing of Stripe webhook event initiated.");

        return "Processed - from - Service";
    }

}
