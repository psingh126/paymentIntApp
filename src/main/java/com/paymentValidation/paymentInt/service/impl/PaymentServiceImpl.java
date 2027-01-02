package com.paymentValidation.paymentInt.service.impl;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.constants.ValidatorRuleEnum;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.helper.StripeProviderHelper;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.pojo.PaymentRes;
import com.paymentValidation.paymentInt.service.interfaces.PaymentService;
import com.paymentValidation.paymentInt.stripeProvider.CheckoutSessionRes;
import com.paymentValidation.paymentInt.validationCache.ValidatorCache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;


@Slf4j
@Service
public class PaymentServiceImpl implements PaymentService {

    private final ApplicationContext applicationContext;
    private final ValidatorCache validatorCache;
    private final StripeProviderHelper stripeProviderHelper;
    private final StripeProviderClient stripeProviderClient;

    public PaymentServiceImpl(ApplicationContext applicationContext,
            StripeProviderClient stripeProviderClient,
            StripeProviderHelper stripeProviderHelper,
            ValidatorCache validatorCache) {
        this.applicationContext = applicationContext;
        this.stripeProviderClient = stripeProviderClient;
        this.stripeProviderHelper = stripeProviderHelper;
        this.validatorCache = validatorCache;
    }

    @Override
    public PaymentRes createPayment(PaymentRequest paymentDetails) {
        log.info("Creating payment with details: {}", paymentDetails);

        stripeProviderHelper.requireConfigured();

        ValidatorRuleEnum rule = ValidatorRuleEnum.DUPLICATION_TXN_RULE;
        if (!validatorCache.getValidatorRules().contains(rule.getValidatorName())) {
            log.error("Required validator {} is not active", rule);
            ErrorCodeEnum error = ErrorCodeEnum.VALIDATOR_NOT_FOUND;
            throw new ValidationException(error.getErrorCode(), error.getErrorMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
        log.info("Running validator: {}", rule);
        applicationContext.getBean(rule.getValidatorClass()).validatePayment(paymentDetails);

        log.info("All validators passed successfully. Proceeding with payment processing.");

        // Invoke Stripe Provider Microservice
        log.info("Invoking Stripe provider microservice for payment processing");
        HttpRequest httpRequest = stripeProviderHelper.prepareHttpRequest(paymentDetails);
        
        // Pass the prepared request to Stripe provider client and get response
        ResponseEntity<String> stripeResponse = stripeProviderClient.makeHttpCall(httpRequest);
        log.info("Stripe payment response: {}", stripeResponse.getBody());

        CheckoutSessionRes response = stripeProviderHelper.processHttpResponse(stripeResponse);
        
        log.info("Processed Stripe response: {}", response);
        
        // Populate PaymentRes from SPCheckoutSessionRes
        PaymentRes paymentRes = new PaymentRes();
        paymentRes.setId(response.getProviderReference());
        paymentRes.setHostedPageUrl(response.getHostUrl());
        
        log.info("PaymentRes populated with id: {}, hostedPageUrl: {}", 
                paymentRes.getId(), paymentRes.getHostedPageUrl());

        return paymentRes;
    }
}
