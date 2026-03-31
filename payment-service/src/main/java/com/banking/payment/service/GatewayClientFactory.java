package com.banking.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Factory that selects the correct GatewayClient by gateway name.
 */
@Component
@RequiredArgsConstructor
public class GatewayClientFactory {

    private final List<GatewayClient> clients;

    private Map<String, GatewayClient> clientMap;

    @jakarta.annotation.PostConstruct
    public void init() {
        clientMap = clients.stream()
                .collect(Collectors.toMap(
                        c -> c.getSupportedGateway().toUpperCase(),
                        Function.identity()
                ));
    }

    public GatewayClient getClient(String gateway) {
        GatewayClient client = clientMap.get(gateway.toUpperCase());
        if (client == null) {
            throw new IllegalArgumentException("Unsupported payment gateway: " + gateway
                    + ". Supported: " + clientMap.keySet());
        }
        return client;
    }
}

