package com.paymentValidation.paymentInt.stripeProvider;

import lombok.Data;
import java.util.List;

@Data
public class CheckoutSessionReq {


    private String cancelUrl;
    private String successUrl;
    private List<LineItem> lineItems;


    public static class LineItem {
        private String Currency;
        private String productName;
        private Integer amount;
        private Integer quantity;
    }

}
