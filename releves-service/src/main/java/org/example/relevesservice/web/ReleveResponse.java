package org.example.relevesservice.web;

import org.example.relevesservice.entities.Releve;
import org.example.relevesservice.entities.ReleveLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** lines est null dans la liste, et rempli dans le détail d'un relevé. */
public record ReleveResponse(Long id, String accountId, String accountType, String month,
                             BigDecimal openingBalance, BigDecimal totalCredits, BigDecimal totalDebits,
                             BigDecimal closingBalance, Instant generatedAt, List<ReleveLine> lines) {

    static ReleveResponse summary(Releve r) {
        return of(r, null);
    }

    static ReleveResponse details(Releve r) {
        return of(r, List.copyOf(r.getLines()));
    }

    private static ReleveResponse of(Releve r, List<ReleveLine> lines) {
        return new ReleveResponse(r.getId(), r.getAccountId(), r.getAccountType(), r.getStatementMonth(),
                r.getOpeningBalance(), r.getTotalCredits(), r.getTotalDebits(), r.getClosingBalance(),
                r.getGeneratedAt(), lines);
    }
}
