package org.example.relevesservice.service;

import org.example.relevesservice.model.Operation;
import org.example.relevesservice.model.OperationType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/** Les chiffres du relevé d'un compte pour un mois. */
public record StatementFigures(BigDecimal openingBalance, BigDecimal closingBalance,
                               BigDecimal totalCredits, BigDecimal totalDebits,
                               List<Operation> operations) {

    /**
     * ebank-service ne connaît que le solde actuel. On remonte donc le temps : le solde de fin de
     * mois est le solde actuel moins ce qui s'est passé après, et le solde de début est le solde
     * de fin moins les opérations du mois.
     *
     * @param since toutes les opérations depuis le premier jour du mois jusqu'à aujourd'hui
     */
    public static StatementFigures compute(BigDecimal currentBalance, List<Operation> since, YearMonth month) {
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();

        List<Operation> after = since.stream().filter(o -> !o.operationDate().isBefore(end)).toList();
        List<Operation> ofMonth = since.stream()
                .filter(o -> !o.operationDate().isBefore(start) && o.operationDate().isBefore(end))
                .toList();

        BigDecimal closing = scale(currentBalance.subtract(sum(after)));
        BigDecimal opening = scale(closing.subtract(sum(ofMonth)));
        return new StatementFigures(opening, closing,
                total(ofMonth, OperationType.CREDIT), total(ofMonth, OperationType.DEBIT), ofMonth);
    }

    private static BigDecimal sum(List<Operation> operations) {
        return operations.stream().map(Operation::signedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal total(List<Operation> operations, OperationType type) {
        return scale(operations.stream().filter(o -> o.type() == type)
                .map(Operation::amount).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private static BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
