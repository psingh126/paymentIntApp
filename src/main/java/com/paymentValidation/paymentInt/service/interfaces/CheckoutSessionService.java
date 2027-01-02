package com.paymentValidation.paymentInt.service.interfaces;

import com.paymentValidation.paymentInt.pojo.CheckoutSessionRequest;
import com.paymentValidation.paymentInt.pojo.CheckoutSessionRes;

public interface CheckoutSessionService {

    CheckoutSessionRes createSession(CheckoutSessionRequest request);

}
