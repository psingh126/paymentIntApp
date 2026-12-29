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
import com.paymentValidation.paymentInt.validationValidatorCache.ValidatorCache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
public class PaymentServiceImpl implements PaymentService {

    private final ApplicationContext applicationContext;
    private final StripeProviderClient stripeProviderClient;
    private final StripeProviderHelper stripeProviderHelper;
    private final ValidatorCache validatorCache;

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
    public PaymentRes createPayment(PaymentRequest request, String paymentDetails) {

        validatorCache.getValidatorRules().forEach(rule -> {
            Class<? extends BusinessValidator> validatorClass = ValidatorRuleEnum
                .getValidatorClassByName(rule);
            BusinessValidator bean = applicationContext.getBean(validatorClass);
            bean.validatePayment(request);

            log.info("Validated payment with rule: {}", rule);
        });

        log.info("Invoking Stripe provider microservice for payment processing");
        HttpRequest httpRequest = StringUtils.hasText(paymentDetails)
                ? stripeProviderHelper.prepareHttpRequest(paymentDetails)
                : stripeProviderHelper.prepareHttpResponse(request, new HttpRequest());
        ResponseEntity<String> stripeResponse = stripeProviderClient.httpCall(httpRequest);
        CheckoutSessionRes checkoutSessionRes = stripeProviderHelper.processHttpResponse(stripeResponse);

        // Populate PaymentRes from CheckoutSessionRes
        PaymentRes paymentRes = new PaymentRes();
        paymentRes.setId(checkoutSessionRes.getProviderReference());
        paymentRes.setHostedPageUrl(checkoutSessionRes.getHostUrl());
        return paymentRes;
    }
}
