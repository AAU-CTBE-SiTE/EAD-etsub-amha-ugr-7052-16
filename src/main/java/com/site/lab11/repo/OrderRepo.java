package com.site.lab11.repo;

import com.site.lab11.entity.Orders;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface OrderRepo extends MongoRepository<Orders, String> {
    List<Orders> findByCustomerId(String customerId);
}