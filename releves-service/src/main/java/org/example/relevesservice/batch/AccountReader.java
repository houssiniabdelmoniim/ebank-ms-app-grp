package org.example.relevesservice.batch;

import org.example.relevesservice.feign.EbankRestClient;
import org.example.relevesservice.model.Account;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.stereotype.Component;

import java.util.Iterator;

/** Lit les comptes un par un. StepScope : la liste est rechargée à chaque exécution. */
@Component
@StepScope
public class AccountReader implements ItemReader<Account> {
    private final EbankRestClient ebank;
    private Iterator<Account> accounts;

    public AccountReader(EbankRestClient ebank) {
        this.ebank = ebank;
    }

    @Override
    public Account read() {
        if (accounts == null) accounts = ebank.findAccounts().iterator();
        return accounts.hasNext() ? accounts.next() : null;
    }
}
