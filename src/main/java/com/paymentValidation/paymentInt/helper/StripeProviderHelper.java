package com.paymentValidation.paymentInt.helper;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.stripeProvider.CheckoutSessionRes;
import com.paymentValidation.paymentInt.stripeProvider.ErrorResponse;
import com.paymentValidation.paymentInt.util.JsonUtil;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Locale;

@Slf4j
@Component
public class StripeProviderHelper {
    private final StripeProviderClient stripeProviderClient;
    private final String stripeSecretKey;
    private final JsonUtil jsonUtil;

    @Value("${stripe-url:${stripe.url:}}")
    private String url;

    public StripeProviderHelper(StripeProviderClient stripeProviderClient, JsonUtil jsonUtil,
            @Value("${stripe.secret-key:}") String stripeSecretKey) {
        this.stripeProviderClient = stripeProviderClient;
        this.jsonUtil = jsonUtil;
        this.stripeSecretKey = stripeSecretKey;
    }

    public void requireConfigured() {
        if (!StringUtils.hasText(url) || !StringUtils.hasText(stripeSecretKey)) {
            throw new ValidationException(
                    ErrorCodeEnum.HTTP_REQUEST_FAILED.getErrorCode(),
                    ErrorCodeEnum.HTTP_REQUEST_FAILED.getErrorMessage(),
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * Builds the checkout-session request and executes it end to end:
     * prepare -> send -> parse.
     */
    public CheckoutSessionRes createCheckoutSession(PaymentRequest request) {
        HttpRequest httpRequest = prepareHttpRequest(request);
        ResponseEntity<String> httpResponse = stripeProviderClient.makeHttpCall(httpRequest);
        return processHttpResponse(httpResponse);
    }

    public HttpRequest prepareHttpRequest(PaymentRequest request) {
        requireConfigured();
        PaymentRequest.Payment payment = request.getPayment();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(stripeSecretKey);
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("Idempotency-Key", payment.getMerchantTxnRef());

        return new HttpRequest(checkoutForm(payment), HttpMethod.POST, url, headers);
    }

    private MultiValueMap<String, String> checkoutForm(PaymentRequest.Payment payment) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("mode", "payment");
        form.add("success_url", payment.getSuccessUrl());
        form.add("cancel_url", payment.getCancelUrl());

        List<PaymentRequest.LineItem> items = payment.getLineItems();
        for (int i = 0; i < items.size(); i++) {
            PaymentRequest.LineItem item = items.get(i);
            String prefix = "line_items[" + i + "]";
            form.add(prefix + "[quantity]", item.getQuantity().toString());
            form.add(prefix + "[price_data][currency]", item.getCurrency().toLowerCase(Locale.ROOT));
            form.add(prefix + "[price_data][unit_amount]", item.getUnitAmount().toString());
            form.add(prefix + "[price_data][product_data][name]", item.getProductName());
        }
        return form;
    }

    public CheckoutSessionRes processHttpResponse(ResponseEntity<String> httpResponse) {
        log.info("CheckoutSessionHelper: Processing checkout session response: {}", httpResponse);

        if (httpResponse.getStatusCode().is2xxSuccessful()) {
            CheckoutSessionRes stripeCheckoutSession = mapSuccessResponse(httpResponse.getBody());
            if (stripeCheckoutSession == null
                    || isBlank(stripeCheckoutSession.getProviderReference())
                    || isBlank(stripeCheckoutSession.getHostUrl())) {
                log.error("CheckoutSessionHelper: Invalid checkout session response. Missing id or url.");
                throw new ValidationException(
                        ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorCode(),
                        ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorMessage(),
                        HttpStatus.BAD_GATEWAY);
            }
            return stripeCheckoutSession;
        }

        if (httpResponse.getStatusCode().is4xxClientError()
                || httpResponse.getStatusCode().is5xxServerError()) {
            ErrorResponse stripeErrorResponse;
            try {
                stripeErrorResponse = jsonUtil.convertJsonToObject(
                        httpResponse.getBody(), ErrorResponse.class);
            } catch (ValidationException e) {
                log.error("CheckoutSessionHelper: Unparseable error response. Status code: {}, Body: {}",
                        httpResponse.getStatusCode(), httpResponse.getBody());
                throw new ValidationException(
                        ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorCode(),
                        ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorMessage(),
                        HttpStatus.BAD_GATEWAY);
            }

            log.error("CheckoutSessionHelper: Failed to create checkout session. Status code: {}, Response body: {}",
                    httpResponse.getStatusCode(), httpResponse.getBody());

            if (stripeErrorResponse == null
                    || (!StringUtils.hasText(stripeErrorResponse.getErrorCode())
                            && !StringUtils.hasText(stripeErrorResponse.getErrorMessage()))) {
                throw new ValidationException(
                        ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorCode(),
                        ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorMessage(),
                        HttpStatus.BAD_GATEWAY);
            }

            String message = stripeErrorResponse.getErrorMessage();
            throw new ValidationException(
                    StringUtils.hasText(stripeErrorResponse.getErrorCode())
                            ? stripeErrorResponse.getErrorCode()
                            : ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorCode(),
                    StringUtils.hasText(message) ? message
                            : ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorMessage(),
                    (HttpStatus) httpResponse.getStatusCode());
        }

        log.error("CheckoutSessionHelper: Failed to create checkout session. Status code: {}, Response body: {}",
                httpResponse.getStatusCode(), httpResponse.getBody());
        throw new ValidationException(
                ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorCode(),
                ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorMessage(),
                HttpStatus.BAD_GATEWAY);
    }

    /**
     * Maps both the provider's native response (providerReference/hostUrl) and Stripe's
     * own format (id/url) onto CheckoutSessionRes.
     */
    private CheckoutSessionRes mapSuccessResponse(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }

        JsonNode node;
        try {
            node = new ObjectMapper().readTree(body);
        } catch (Exception e) {
            log.error("CheckoutSessionHelper: Unparseable checkout session response", e);
            throw new ValidationException(
                    ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorCode(),
                    ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorMessage(),
                    HttpStatus.BAD_GATEWAY);
        }

        String providerReference = textOrNull(node, "providerReference");
        String hostUrl = textOrNull(node, "hostUrl");

        if (providerReference == null && node.hasNonNull("id")) {
            providerReference = node.get("id").asText();
        }
        if (hostUrl == null && node.hasNonNull("url")) {
            hostUrl = node.get("url").asText();
        }

        return CheckoutSessionRes.builder()
                .providerReference(providerReference)
                .hostUrl(hostUrl)
                .build();
    }

    private String textOrNull(JsonNode node, String field) {
        return node.hasNonNull(field) && StringUtils.hasText(node.get(field).asText())
                ? node.get(field).asText()
                : null;
    }

    private boolean isBlank(String value) {
        return !StringUtils.hasText(value);
    }
}
