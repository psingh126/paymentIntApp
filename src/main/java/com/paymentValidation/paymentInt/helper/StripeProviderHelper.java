package com.paymentValidation.paymentInt.helper;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.stripeProvider.CheckoutSessionReq;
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

@Data
@RequiredArgsConstructor
@Slf4j
@Component
public class StripeProviderHelper {
    private final StripeProviderClient stripeProviderClient;
    private final JsonUtil jsonUtil;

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
        formData.setLineItems(convertedLineItems);
       }


   
        return request;
    }
}
