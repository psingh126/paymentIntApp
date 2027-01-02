package com.paymentValidation.paymentInt.stripeProvider;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CheckoutSessionRes {

    private String providerReference;


    private String hostUrl;

}
