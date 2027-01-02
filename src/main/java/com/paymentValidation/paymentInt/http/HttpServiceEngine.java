package com.paymentValidation.paymentInt.http;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.exception.ValidationException;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;

@Slf4j
@Component
public class HttpServiceEngine {
    public final RestClient restClient;

    public HttpServiceEngine(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    /**
     * Validates the request and forwards it to the configured endpoint. Returns the raw
     * upstream response for both success and 4xx/5xx statuses so callers can decide how
     * to interpret provider errors.
     */
    public ResponseEntity<String> executeRequest(HttpRequest httpRequest) {
        validate(httpRequest);

        try {
            RestClient.RequestBodySpec requestSpec = restClient.method(httpRequest.getMethod())
                    .uri(URI.create(httpRequest.getUrl().trim()));

            if (httpRequest.getHeaders() != null) {
                requestSpec.headers(headers -> headers.addAll(httpRequest.getHeaders()));
            }

            RestClient.ResponseSpec responseSpec = httpRequest.getBody() != null
                    ? requestSpec.body(httpRequest.getBody()).retrieve()
                    : requestSpec.retrieve();

            ResponseEntity<String> httpResponse = responseSpec
                    .onStatus(response -> false) // do not throw on 4xx/5xx
                    .toEntity(String.class);

            log.info("HttpServiceEngine: HTTP call completed with httpResponse: {}", httpResponse);
            return httpResponse;
        } catch (HttpStatusCodeException e) {
            log.error("HttpServiceEngine: Upstream returned error status {}", e.getStatusCode());
            String responseBody = e.getResponseBodyAsString();
            return new ResponseEntity<>(
                    responseBody != null && !responseBody.isEmpty() ? responseBody : null,
                    e.getResponseHeaders(),
                    e.getStatusCode());
        } catch (RestClientException e) {
            log.error("HttpServiceEngine: Transport failure during HTTP call", e);
            throw new ValidationException(
                    ErrorCodeEnum.HTTP_REQUEST_FAILED.getErrorCode(),
                    ErrorCodeEnum.HTTP_REQUEST_FAILED.getErrorMessage(),
                    HttpStatus.BAD_GATEWAY);
        } catch (Exception e) {
            log.error("HttpServiceEngine: Exception occurred during HTTP call", e);
            throw new ValidationException(
                    ErrorCodeEnum.HTTP_SERVICE_ERROR.getErrorCode(),
                    ErrorCodeEnum.HTTP_SERVICE_ERROR.getErrorMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void validate(HttpRequest httpRequest) {
        if (httpRequest == null
                || httpRequest.getMethod() == null
                || httpRequest.getUrl() == null
                || httpRequest.getUrl().isBlank()) {
            throw new ValidationException(
                    ErrorCodeEnum.INVALID_HTTP_REQUEST.getErrorCode(),
                    ErrorCodeEnum.INVALID_HTTP_REQUEST.getErrorMessage(),
                    HttpStatus.BAD_REQUEST);
        }

        String url = httpRequest.getUrl().trim();
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw invalidRequest();
        }
        String scheme = uri.getScheme();
        if (scheme == null
                || uri.getHost() == null
                || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw invalidRequest();
        }
    }

    private ValidationException invalidRequest() {
        return new ValidationException(
                ErrorCodeEnum.INVALID_HTTP_REQUEST.getErrorCode(),
                ErrorCodeEnum.INVALID_HTTP_REQUEST.getErrorMessage(),
                HttpStatus.BAD_REQUEST);
    }
}
