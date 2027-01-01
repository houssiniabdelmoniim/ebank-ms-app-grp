package org.example.relevesservice.batch;

import org.example.relevesservice.entities.Releve;
import org.example.relevesservice.feign.EbankRestClient;
import org.example.relevesservice.model.Account;
import org.example.relevesservice.service.StatementFigures;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;

/** Calcule le relevé d'un compte pour le mois passé en paramètre du job. */
@Component
@StepScope
public class ReleveProcessor implements ItemProcessor<Account, Releve> {
    private final EbankRestClient ebank;
    private final YearMonth month;
    private final ZoneId zone;

    public ReleveProcessor(EbankRestClient ebank,
                           @Value("#{jobParameters['month']}") String month,
                           @Value("${releves.zone}") String zone) {
        this.ebank = ebank;
        this.month = YearMonth.parse(month);
        this.zone = ZoneId.of(zone);
    }

    @Override
    public Releve process(Account account) {
        // Compte ouvert après la fin du mois : pas de relevé (null = élément ignoré)
        Instant endOfMonth = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();
        if (account.createdAt() != null && !account.createdAt().isBefore(endOfMonth)) return null;

        var operations = ebank.findOperationsSince(account.id(), month.atDay(1).toString());
        return new Releve(account, month, StatementFigures.compute(account.balance(), operations, month));
    }
}
