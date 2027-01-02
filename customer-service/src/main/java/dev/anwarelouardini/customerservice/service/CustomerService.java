package dev.anwarelouardini.customerservice.service;

import dev.anwarelouardini.customerservice.entities.Customer;
import dev.anwarelouardini.customerservice.repository.CustomerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CustomerService {
    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public List<Customer> findAll() {
        return customerRepository.findAll();
    }

    public Customer findById(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer with id " + id + " not found"));
    }

    public Customer save(Customer customer) {
        if (!StringUtils.hasText(customer.getName()) || !StringUtils.hasText(customer.getEmail())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer name and email are required");
        }
        // Un id reçu dans la requête écraserait un client existant
        customer.setId(null);
        return customerRepository.save(customer);
    }
}
