package com.paymentValidation.paymentInt.dto;

import lombok.Data;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

@Data
public class HttpReq {
    private HttpMethod method;
    private String url;
    private HttpHeaders headers;
    private Object reqBody;

    public HttpRequest toHttpRequest() {
        return new HttpRequest(reqBody, method, url, headers);
    }
}
