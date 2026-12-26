package com.paymentValidation.paymentInt.helper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.dto.HttpResponse;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.stripeProvider.CheckoutSessionReq;
import com.paymentValidation.paymentInt.stripeProvider.CheckoutSessionRes;
import com.paymentValidation.paymentInt.util.JsonUtil;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collector;
import java.util.stream.Collectors;

@Data
@RequiredArgsConstructor
@Slf4j
@Component
public class StripeProviderHelper {
    private final StripeProviderClient stripeProviderClient;
    private final JsonUtil jsonUtil;
    private final ObjectMapper objectMapper;

    @Value("${Stripe_URL}")
    private String url;

    public HttpRequest prepareHttpResponse(PaymentRequest paymentRequest, HttpRequest request) {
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

        List<CheckoutSessionReq.LineItem> convertedLineItems = convertLineItems(paymentRequest.getLineItems());
        CheckoutSessionReq data = new CheckoutSessionReq();
        data.setLineItems(convertedLineItems);

        HttpRequest httpRequest = new HttpRequest();
        httpRequest.setHeaders(headers);
        httpRequest.setBody(jsonUtil.toJson(data));

        log.info("Prepared HTTP request body: {}", httpRequest.getBody());
        log.info("Prepared HTTP request URL: {}", url);

        HttpRequest httpRequest = new HttpRequest();
        httpRequest.setHeaders(headers);
        httpRequest.setBody(jsonUtil.toJson(data));

        log.info("Prepared HTTP request body: {}", httpRequest.getBody());
        log.info("Prepared HTTP request URL: {}", url);

        String dataJson = jsonUtil.convertObjectToJson(data);
        log.info("Prepared HTTP request JSON: {}", dataJson);
        httpRequest.setBody(dataJson);
        log.info("Final HTTP request body set: {}", httpRequest.getBody());
        log.info("Final HTTP request URL: {}", url);


        return httpRequest;
    }

    private List<CheckoutSessionReq.LineItem> convertLineItems(List<PaymentRequest.LineItem> lineItems) {
        if (lineItems == null) {
            log.info("No line items to convert");
            return List.of();
        }
        if (lineItems.isEmpty()) {
            log.info("No line items to convert");
        }
        return lineItems.stream()
                .map(item -> {
                    CheckoutSessionReq.LineItem lineItem = new CheckoutSessionReq.LineItem();
                    lineItem.setProductName(item.getProductName());
                    lineItem.setAmount(item.getAmount());
                    lineItem.setCurrency(item.getCurrency());
                    lineItem.setQuantity(item.getQuantity());
                    return lineItem;
                })
               .collect(Collectors.toList());
    }
    public CheckoutSessionRes processHttpResponse(HttpResponse response) {
        String responseBody = response.getBody();
        log.info("Processing HTTP response body: {}", responseBody);
        try {
            return objectMapper.readValue(responseBody, CheckoutSessionRes.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid checkout session response", e);
        }

        if (response.getStatusCode() != 200) {
            throw new IllegalArgumentException("Invalid HTTP response status: " + response.getStatusCode());
        }

        CheckoutSessionRes checkoutSessionRes = jsonUtil.convertJsonToObject(responseBody, CheckoutSessionRes.class);
        return checkoutSessionRes;

        
    }
      



