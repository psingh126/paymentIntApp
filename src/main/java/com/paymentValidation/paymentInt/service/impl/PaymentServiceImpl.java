package com.paymentValidation.paymentInt.service.impl;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.constants.ValidatorRuleEnum;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.helper.StripeProviderHelper;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.pojo.PaymentRes;
import com.paymentValidation.paymentInt.service.interfaces.BusinessValidator;
import com.paymentValidation.paymentInt.service.interfaces.PaymentService;
import com.paymentValidation.paymentInt.stripeProvider.CheckoutSessionRes;
import com.paymentValidation.paymentInt.validationCache.ValidatorCache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;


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

        List<String> validatorRules = validatorCache.getValidatorRules();
        log.info("Validator rule list from properties rules: {}", validatorRules);

        validatorRules.forEach(rule -> {
            log.info("Validator rule: {}", rule);
            Class<? extends BusinessValidator> validatorClass = ValidatorRuleEnum
                    .getValidatorClassByName(rule);

            BusinessValidator bean = applicationContext.getBean(validatorClass);
            log.info("Running validator: {} - Bean reference: {}", validatorClass.getSimpleName(), bean);

            bean.validatePayment(paymentDetails);
        });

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
        