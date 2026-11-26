package com.craft.order.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class CustomerRestClientConfig {

    @Bean
    public RestClient customerRestClient(
            RestClient.Builder builder,
            @Value("${customer.service.base-url:http://localhost:8081}") String customerServiceBaseUrl) {
        return builder
                .baseUrl(customerServiceBaseUrl)
                .build();
    }
}