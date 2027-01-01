package org.example.relevesservice;

import org.example.relevesservice.model.Operation;
import org.example.relevesservice.model.OperationType;
import org.example.relevesservice.service.StatementFigures;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StatementFiguresTests {
    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);

    private static Operation op(String date, OperationType type, String amount) {
        return new Operation(LocalDateTime.parse(date), type, new BigDecimal(amount), "test");
    }

    @Test
    void goesBackFromTheCurrentBalance() {
        var figures = StatementFigures.compute(new BigDecimal("1500.00"), List.of(
                op("2026-12-01T00:00:00", OperationType.CREDIT, "1000.00"),
                op("2026-12-31T23:59:59", OperationType.DEBIT, "300.50"),
                op("2027-01-01T00:00:00", OperationType.CREDIT, "200.00")), DECEMBER);

        assertThat(figures.closingBalance()).isEqualByComparingTo("1300.00");
        assertThat(figures.openingBalance()).isEqualByComparingTo("600.50");
        assertThat(figures.totalCredits()).isEqualByComparingTo("1000.00");
        assertThat(figures.totalDebits()).isEqualByComparingTo("300.50");
        assertThat(figures.operations()).hasSize(2);
    }

    @Test
    void monthWithoutOperationKeepsTheBalance() {
        var figures = StatementFigures.compute(new BigDecimal("80"), List.of(), DECEMBER);

        assertThat(figures.openingBalance()).isEqualByComparingTo("80.00");
        assertThat(figures.closingBalance()).isEqualByComparingTo("80.00");
        assertThat(figures.totalCredits()).isEqualByComparingTo("0");
    }
}
