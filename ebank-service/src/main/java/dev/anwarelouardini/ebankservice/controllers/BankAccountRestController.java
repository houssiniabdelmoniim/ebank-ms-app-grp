package dev.anwarelouardini.ebankservice.controllers;

import dev.anwarelouardini.ebankservice.entities.BankAccount;
import dev.anwarelouardini.ebankservice.security.AccountAccess;
import dev.anwarelouardini.ebankservice.service.BankAccountService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class BankAccountRestController {
    private final BankAccountService bankAccountService;
    private final AccountAccess accountAccess;

    public BankAccountRestController(BankAccountService bankAccountService, AccountAccess accountAccess) {
        this.bankAccountService = bankAccountService;
        this.accountAccess = accountAccess;
    }

    @GetMapping("/accounts")
    public List<BankAccount> findAllBankAccounts(Authentication user) {
        if (accountAccess.seesAllAccounts(user)) return bankAccountService.findAll();
        return accountAccess.customerIdOf(user).map(bankAccountService::findByCustomer).orElse(List.of());
    }

    @GetMapping("/accounts/{id}")
    public BankAccount getBankAccountById(@PathVariable String id, Authentication user) {
        BankAccount bankAccount = bankAccountService.findById(id);
        // Le compte d'un autre client répond 404, comme un compte inexistant
        if (!accountAccess.canRead(user, bankAccount.getCustomerId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return bankAccount;
    }

    @PostMapping("/accounts")
    public BankAccount saveBankAccount(@RequestBody BankAccount bankAccount) {
        return bankAccountService.save(bankAccount);
    }

}
