package com.qanycom.networkchaos.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qanycom.networkchaos.api.CheckoutRequest;
import com.qanycom.networkchaos.api.CheckoutResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

@Component
public class PaymentGatewayClient {

    private final String gatewayBaseUrl;
    private final Duration requestTimeout;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public PaymentGatewayClient(
            @Value("${payment-gateway.base-url}") String gatewayBaseUrl,
            @Value("${payment-gateway.request-timeout:900ms}") Duration requestTimeout,
            ObjectMapper objectMapper
    ) {
        this.gatewayBaseUrl = gatewayBaseUrl;
        this.requestTimeout = requestTimeout;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(1))
                .build();
    }

    public CheckoutResponse createPayment(String idempotencyKey, CheckoutRequest checkoutRequest) {
        String requestBody = writeJson(new GatewayPaymentRequest(checkoutRequest.email(), checkoutRequest.plan()));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(gatewayBaseUrl + "/payments"))
                .timeout(requestTimeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("Idempotency-Key", idempotencyKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return mapResponse(response);
        } catch (HttpTimeoutException exception) {
            throw new GatewayTimeoutException(
                    "The payment gateway did not answer in time. Retrying with the same key is safe.",
                    exception
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new GatewayUnavailableException("The payment request was interrupted");
        } catch (IOException exception) {
            throw new GatewayUnavailableException("The payment gateway is unreachable");
        }
    }

    private CheckoutResponse mapResponse(HttpResponse<String> response) {
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            GatewayPaymentResponse payment = readJson(response.body(), GatewayPaymentResponse.class);
            return new CheckoutResponse(payment.paymentId(), payment.status(), payment.message());
        }

        if (response.statusCode() == 409) {
            throw new GatewayConflictException("The idempotency key was already used with another payload");
        }

        if (response.statusCode() >= 500) {
            throw new GatewayUnavailableException("The payment gateway is temporarily unavailable");
        }

        throw new GatewayUnavailableException("Unexpected payment gateway response: " + response.statusCode());
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize payment request", exception);
        }
    }

    private <T> T readJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to parse payment gateway response", exception);
        }
    }

    private record GatewayPaymentRequest(String email, String plan) {
    }

    private record GatewayPaymentResponse(String paymentId, String status, String message) {
    }
}
