package dev.anwarelouardini.ebankservice.service;

import dev.anwarelouardini.ebankservice.entities.BankAccount;
import dev.anwarelouardini.ebankservice.feign.CustomerRestClient;
import dev.anwarelouardini.ebankservice.repository.BankAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class BankAccountService {
    private static final List<String> TYPES = List.of("CURRENT-ACCOUNT", "SAVING-ACCOUNT");

    private final CustomerRestClient customerRestClient;
    private final BankAccountRepository bankAccountRepository;

    public BankAccountService(BankAccountRepository bankAccountRepository, CustomerRestClient customerRestClient) {
        this.bankAccountRepository = bankAccountRepository;
        this.customerRestClient = customerRestClient;
    }

    public List<BankAccount> findAll() {
        return bankAccountRepository.findAll();
    }

    public List<BankAccount> findByCustomer(Long customerId) {
        return bankAccountRepository.findByCustomerId(customerId);
    }

    public double getTotalBalance(Long customerId) {
        return findByCustomer(customerId).stream().mapToDouble(BankAccount::getBalance).sum();
    }

    public BankAccount findById(String id) {
        BankAccount bankAccount = bankAccountRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bank account with id " + id + " not found"));
        bankAccount.setCustomer(customerRestClient.getCustomerById(bankAccount.getCustomerId()));
        return bankAccount;
    }

    public BankAccount save(BankAccount bankAccount) {
        check(bankAccount.getType() != null && TYPES.contains(bankAccount.getType()), "type must be one of " + TYPES);
        check(bankAccount.getCustomerId() != null, "customerId is required");
        check(Double.isFinite(bankAccount.getBalance()) && bankAccount.getBalance() >= 0, "balance cannot be negative");
        try {
            bankAccount.setId(UUID.randomUUID().toString());
            bankAccount.setCreatedAt(new Date());
            return bankAccountRepository.save(bankAccount);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    private void check(boolean valid, String message) {
        if (!valid) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
