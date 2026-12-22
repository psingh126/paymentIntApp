package com.paymentValidation.paymentInt.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpHeaders;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HttpRequest {

    private Object body;
    private HttpMethod method;
    private String url;
    private HttpHeaders headers;
}
