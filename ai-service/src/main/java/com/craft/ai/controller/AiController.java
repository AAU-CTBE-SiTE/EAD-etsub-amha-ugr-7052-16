package com.craft.ai.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.io.InputStream;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final List> dataset;
    private final RestClient restClient;
    private final String orderServiceBaseUrl;

    public AiController(
            ObjectMapper objectMapper,
            @Value("${order.service.base-url:http://localhost:8082}") String orderServiceBaseUrl) throws Exception {
        this.orderServiceBaseUrl = orderServiceBaseUrl;
        this.restClient = RestClient.create();
        InputStream is = new ClassPathResource("data/orders-dataset.json").getInputStream();
        this.dataset = objectMapper.readValue(is, new TypeReference<>() {});
    }

    @PostMapping("/ask")
    public Map<String, String> ask(@RequestBody Map<String, String> body) {
        String question = body.getOrDefault("Question", body.getOrDefault("question", "")).trim();
        List> records = new ArrayList<>(dataset);

        // Optionally include live orders from order-service if available
        try {
            List> liveOrders = restClient.get()
                    .uri(orderServiceBaseUrl + "/api/orders")
                    .retrieve()
                    .body(new org.springframework.core.ParameterizedTypeReference<>() {});
            if (liveOrders != null) {
                for (Map<String, Object> o : liveOrders) {
                    String cid = String.valueOf(o.getOrDefault("customerId", ""));
                    String item = String.valueOf(o.getOrDefault("item", o.getOrDefault("product", "an item")));
                    if (!cid.isBlank()) {
                        records.add(Map.of(
                                "customerId", cid,
                                "customerName", "Customer " + cid,
                                "item", item
                        ));
                    }
                }
            }
        } catch (Exception ignored) {
            // Fall back cleanly to the dataset when order-service isn't queried or unreachable
        }

        String answer = generateAnswer(question, records);
        return Map.of("question", question, "answer", answer);
    }

    private String generateAnswer(String question, List> records) {
        String lower = question.toLowerCase();

        // Count question: "How many orders does customer 101 order?"
        Matcher countMatcher = Pattern.compile("how many orders.*customer\\s+(\\w+)").matcher(lower);
        if (countMatcher.find()) {
            String cid = countMatcher.group(1);
            List<String> items = records.stream()
                    .filter(r -> cid.equalsIgnoreCase(r.get("customerId")))
                    .map(r -> r.get("item"))
                    .toList();
            return "Customer " + cid + " has " + items.size() + " order(s)"
                    + (items.isEmpty() ? "." : ": " + String.join(", ", items) + ".");
        }

        // Who orders what: "who orders what?"
        if (lower.contains("who orders what") || lower.contains("who ordered what")) {
            Map<String, List<String>> byCustomer = new LinkedHashMap<>();
            for (Map<String, String> r : records) {
                String label = r.getOrDefault("customerName", "Customer " + r.get("customerId"));
                byCustomer.computeIfAbsent(label, k -> new ArrayList<>()).add(r.get("item"));
            }
            return byCustomer.entrySet().stream()
                    .map(e -> e.getKey() + " has ordered " + String.join(", ", e.getValue()))
                    .collect(Collectors.joining("; ")) + ".";
        }

        // Specific customer lookup
        Matcher custMatcher = Pattern.compile("customer\\s+(\\w+)").matcher(lower);
        if (custMatcher.find()) {
            String cid = custMatcher.group(1);
            List<String> items = records.stream()
                    .filter(r -> cid.equalsIgnoreCase(r.get("customerId")))
                    .map(r -> r.get("item"))
                    .toList();
            if (!items.isEmpty()) {
                return "Customer " + cid + " has ordered " + String.join(", ", items) + ".";
            }
        }

        return "Based on the learned dataset, here are the recorded orders: "
                + records.stream()
                .map(r -> r.get("customerName") + " ordered " + r.get("item"))
                .collect(Collectors.joining(", ")) + ".";
    }
}