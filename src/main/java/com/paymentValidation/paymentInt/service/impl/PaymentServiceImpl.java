package com.paymentValidation.paymentInt.service.impl;

import org.springframework.stereotype.Service;

import com.paymentValidation.paymentInt.client.StripeProviderClient;
import com.paymentValidation.paymentInt.constants.ValidatorRuleEnum;
import com.paymentValidation.paymentInt.helper.StripeProviderHelper;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import com.paymentValidation.paymentInt.pojo.PaymentRequest;
import com.paymentValidation.paymentInt.service.interfaces.BusinessValidator;

import com.paymentValidation.paymentInt.service.interfaces.PaymentService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class PaymentServiceImpl implements PaymentService {


    private final ApplicationContext applicationContext;
    private final StripeProviderClient stripeProviderClient;
    private final StripeProviderHelper stripeProviderHelper;
    
    

    @Value("${validator.rulelist}")
    private String rulelist;

    public PaymentServiceImpl(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @Override
    public String createPayment(PaymentRequest request, String paymentDetails) {

        log.info("Using rulelist: {}", rulelist);

        List<String> rules = List.of(rulelist.split(","));
        log.info("Parsed rules: {}", rules);

        rules.forEach(rule -> {
            Class<? extends BusinessValidator> validatorClass = ValidatorRuleEnum
                .getValidatorClassByName(rule);
            BusinessValidator bean = applicationContext.getBean(validatorClass);
            bean.validatePayment(request);

            log.info("Validated payment with rule: {}", rule);
        });

        log.info("Payment creation process completed.");
        log.info("Returning response: Payment Created");

        return "Payment Created. "
                +  "Proceeding with Payment Processing";
    }
}
