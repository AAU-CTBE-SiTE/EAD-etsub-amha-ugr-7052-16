package com.craft.customer.service;

import com.craft.customer.model.Customer;
import com.craft.customer.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public List<Customer> findAllCustomers() {
        return customerRepository.findAll();
    }

    public Customer findCustomerById(String id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Customer record not found for id: " + id));
    }

    public Customer saveCustomer(Customer customer) {
        if (customer.getName() == null || customer.getName().isBlank()) {
            throw new IllegalArgumentException("Customer name is required");
        }
        return customerRepository.save(customer);
    }

    public void deleteCustomerById(String id) {
        if (!customerRepository.existsById(id)) {
            throw new RuntimeException("Cannot delete; customer not found for id: " + id);
        }
        customerRepository.deleteById(id);
    }
}