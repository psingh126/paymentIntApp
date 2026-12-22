package com.paymentValidation.paymentInt.http;

import com.paymentValidation.paymentInt.constants.ErrorCodeEnum;
import com.paymentValidation.paymentInt.dto.HttpRequest;
import com.paymentValidation.paymentInt.exception.ValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;

@Slf4j
@Component
public class HttpServiceEngine {
    private final RestClient restClient;

    public HttpServiceEngine(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    public ResponseEntity<String> executeRequest(HttpRequest request) {
        if (request == null || request.getMethod() == null || request.getUrl() == null) {
            throw invalidRequest();
        }

        try {
            URI uri = URI.create(request.getUrl());
            if (uri.getHost() == null || !("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()))) {
                throw invalidRequest();
            }

            var outgoing = restClient.method(request.getMethod()).uri(uri);
            if (request.getHeaders() != null) {
                outgoing.headers(headers -> headers.addAll(request.getHeaders()));
            }
            if (request.getBody() != null) {
                outgoing.body(request.getBody());
            }
            return outgoing.retrieve().toEntity(String.class);
        } catch (HttpClientErrorException | HttpServerErrorException ex) {
            return errorResponse(ex.getStatusCode(), ex.getResponseHeaders(), ex.getResponseBodyAsString());
        } catch (IllegalArgumentException ex) {
            throw invalidRequest();
        } catch (RestClientException ex) {
            ErrorCodeEnum error = ErrorCodeEnum.HTTP_REQUEST_FAILED;
            throw new ValidationException(error.getErrorCode(), error.getErrorMessage(), HttpStatus.BAD_GATEWAY);
        }
    }

    private ResponseEntity<String> errorResponse(HttpStatusCode status, HttpHeaders headers, String body) {
        if (status.isSameCodeAs(HttpStatus.SERVICE_UNAVAILABLE) || status.isSameCodeAs(HttpStatus.GATEWAY_TIMEOUT)) {
            log.warn("Upstream service unavailable or timed out with HTTP status {}", status.value());
        }
        var response = ResponseEntity.status(status);
        if (headers != null) {
            response.headers(headers);
        }
        return body.isEmpty() ? response.build() : response.body(body);
    }

    private ValidationException invalidRequest() {
        ErrorCodeEnum error = ErrorCodeEnum.INVALID_HTTP_REQUEST;
        return new ValidationException(error.getErrorCode(), error.getErrorMessage(), HttpStatus.BAD_REQUEST);
    }
}
