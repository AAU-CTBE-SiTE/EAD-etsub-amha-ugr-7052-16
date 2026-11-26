package com.craft.order.service;

import com.craft.order.dto.CustomerDto;
import com.craft.order.dto.OrderWithCustomerResponse;
import com.craft.order.model.Order;
import com.craft.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final RestClient customerRestClient;

    public OrderService(OrderRepository orderRepository, RestClient customerRestClient) {
        this.orderRepository = orderRepository;
        this.customerRestClient = customerRestClient;
    }

    public List<Order> findAllOrders() {
        return orderRepository.findAll();
    }

    public Order findOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order record not found for id: " + id));
    }

    public Order createOrder(Order order) {
        if (order.getCustomerId() == null || order.getCustomerId().isBlank()) {
            throw new IllegalArgumentException("Customer ID is required to create an order");
        }
        return orderRepository.save(order);
    }

    public OrderWithCustomerResponse getOrderWithCustomerDetails(Long orderId) {
        Order order = findOrderById(orderId);

        CustomerDto customer = customerRestClient.get()
                .uri("/api/customers/{id}", order.getCustomerId())
                .retrieve()
                .body(CustomerDto.class);

        return new OrderWithCustomerResponse(order, customer);
    }
}