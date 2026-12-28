package com.paymentValidation.paymentInt.stripeProvider;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CheckoutSessionRes {

    @JsonAlias("id")
    private String providerReference;

    @JsonAlias("url")
    private String hostUrl;

}
