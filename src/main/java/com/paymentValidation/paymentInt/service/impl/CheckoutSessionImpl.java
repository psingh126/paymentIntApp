package com.paymentValidation.paymentInt.service.impl;

import com.paymentValidation.paymentInt.dto.HttpReq;
import com.paymentValidation.paymentInt.helper.StripeProviderHelper;
import com.paymentValidation.paymentInt.pojo.CheckoutSessionRequest;
import com.paymentValidation.paymentInt.pojo.CheckoutSessionRes;
import com.paymentValidation.paymentInt.service.interfaces.CheckoutSessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Slf4j
@RequiredArgsConstructor
@Service
public class CheckoutSessionImpl implements CheckoutSessionService {

    private final StripeClient stripeClient;
    private final StripeProviderHelper checkoutSessionHelper;

    @Override
    public CheckoutSessionRes createSession(CheckoutSessionRequest request) {
        log.info("CheckoutSessionService: Processing create session request");

        HttpReq httpRequest = checkoutSessionHelper.prepareHttpRequest(request);
        ResponseEntity<String> httpResponse = stripeClient.makeHttpCall(httpRequest);
        var stripeCheckoutSession = checkoutSessionHelper.processHttpResponse(httpResponse);

        CheckoutSessionRes response = new CheckoutSessionRes();
        response.setProviderReference(stripeCheckoutSession.getProviderReference());
        response.setHostedPageUrl(stripeCheckoutSession.getHostUrl());
        log.info("Created checkout session {}", response.getProviderReference());
        return response;
    }
}
