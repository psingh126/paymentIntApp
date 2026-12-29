package com.paymentValidation.paymentInt.helper;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import java.util.ArrayList;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.stripeProvider.ErrorResponse;
import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.stripeProvider.CheckoutSessionReq;
import com.paymentValidation.paymentInt.stripeProvider.CheckoutSessionRes;
import com.paymentValidation.paymentInt.util.JsonUtil;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import org.springframework.http.HttpMethod;
import java.util.stream.Collectors;

@Data
@RequiredArgsConstructor
@Slf4j
@Component
public class StripeProviderHelper {
    private final StripeProviderClient stripeProviderClient;
    private final JsonUtil jsonUtil;


    @Value("${stripe.url}")
    private String url;

    public void requireConfigured() {
        if (!StringUtils.hasText(url)) {
            log.error("Stripe checkout is unavailable. Configure stripe.url or STRIPE_URL.");
            ErrorCodeEnum error = ErrorCodeEnum.HTTP_REQUEST_FAILED;
            throw new ValidationException(error.getErrorCode(), error.getErrorMessage(), HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    public HttpRequest prepareHttpRequest(String paymentDetails) {
        PaymentRequest paymentRequest = jsonUtil.convertJsonToObject(paymentDetails, PaymentRequest.class);
        return prepareHttpRequest(paymentRequest);
    }

    public HttpRequest prepareHttpRequest(PaymentRequest paymentRequest) {
        return prepareHttpResponse(paymentRequest, new HttpRequest());
    }

    public HttpRequest prepareHttpResponse(PaymentRequest paymentRequest, HttpRequest request) {
        requireConfigured();
        HttpHeaders headers = request.getHeaders();
        if (headers == null) {
            headers = new HttpHeaders();
            request.setHeaders(headers);
        }
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        PaymentRequest.Payment payment = paymentRequest.getPayment();
        if (payment != null && StringUtils.hasText(payment.getMerchantTxnRef())
                && headers.getFirst("Idempotency-Key") == null) {
            headers.set("Idempotency-Key", payment.getMerchantTxnRef());
        }

        List<CheckoutSessionReq.LineItem> convertedLineItems = convertLineItems(payment == null ? null : payment.getLineItems());
        CheckoutSessionReq data = new CheckoutSessionReq();
        data.setLineItems(convertedLineItems);

        HttpRequest httpRequest = new HttpRequest();
        if (payment != null) {
            data.setSuccessUrl(payment.getSuccessUrl());
            data.setCancelUrl(payment.getCancelUrl());
        }
        headers.setContentType(MediaType.APPLICATION_JSON);
        httpRequest.setMethod(HttpMethod.POST);
        httpRequest.setHeaders(headers);
        httpRequest.setBody(jsonUtil.convertObjectToJson(data));
        httpRequest.setUrl(url);
        log.info("Prepared HTTP request with URL: {} and body: {}", url, httpRequest.getBody());

        return httpRequest;
    }

    private List<CheckoutSessionReq.LineItem> convertLineItems(List<PaymentRequest.LineItem> paymentlineItems) {
       if(paymentlineItems == null || paymentlineItems.isEmpty()) {
            log.info("No line items to convert");
            return new ArrayList<>();
        }
    
        return paymentlineItems.stream()
                .map(paymentItem -> {
                    CheckoutSessionReq.LineItem lineItem = new CheckoutSessionReq.LineItem();
                    lineItem.setProductName(paymentItem.getProductName());
                    lineItem.setAmount(paymentItem.getUnitAmount());
                    lineItem.setCurrency(paymentItem.getCurrency());
                    lineItem.setQuantity(paymentItem.getQuantity());
                    return lineItem;
                })
               .collect(Collectors.toList());
    }

    public CheckoutSessionRes createCheckoutSession(PaymentRequest paymentRequest) {
        HttpRequest request = prepareHttpRequest(paymentRequest);
        return processHttpResponse(stripeProviderClient.httpCall(request));
    }

    public CheckoutSessionRes processHttpResponse(ResponseEntity<String> httpResponse) {
        if (httpResponse == null || !StringUtils.hasText(httpResponse.getBody())) {
            throw invalidCheckoutResponse();
        }
        var status = httpResponse.getStatusCode();
        String body = httpResponse.getBody();
        if (status.isError()) {
            ErrorResponse errorResponse = parseResponse(body, ErrorResponse.class);
            if (errorResponse == null || (!StringUtils.hasText(errorResponse.getErrorCode())
                    && !StringUtils.hasText(errorResponse.getErrorMessage()))) {
                throw invalidCheckoutResponse();
            }
            String code = errorResponse.getErrorCode();
            HttpStatus httpStatus = HttpStatus.resolve(status.value());
            throw new ValidationException(
                    StringUtils.hasText(code) ? code : ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorCode(),
                    prepareErrorMessage(errorResponse),
                    httpStatus != null ? httpStatus : HttpStatus.BAD_GATEWAY);
        }
        if (!status.is2xxSuccessful()) {
            throw invalidCheckoutResponse();
        }
        CheckoutSessionRes session = parseResponse(body, CheckoutSessionRes.class);
        if (session == null || !StringUtils.hasText(session.getProviderReference())
                || !StringUtils.hasText(session.getHostUrl())) {
            throw invalidCheckoutResponse();
        }
        return session;
    }

    private String prepareErrorMessage(ErrorResponse errorResponse) {
        String message = errorResponse.getErrorMessage();
        return StringUtils.hasText(message) ? message : ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE.getErrorMessage();
    }

    private <T> T parseResponse(String body, Class<T> type) {
        try {
            return jsonUtil.convertJsonToObject(body, type);
        } catch (ValidationException ex) {
            throw invalidCheckoutResponse();
        }
    }

    private ValidationException invalidCheckoutResponse() {
        ErrorCodeEnum error = ErrorCodeEnum.INVALID_CHECKOUT_SESSION_RESPONSE;
        return new ValidationException(error.getErrorCode(), error.getErrorMessage(), HttpStatus.BAD_GATEWAY);
    }
}
