package org.example.relevesservice.entities;

import jakarta.persistence.*;
import org.example.relevesservice.model.Account;
import org.example.relevesservice.service.StatementFigures;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Un relevé par compte et par mois : la contrainte unique interdit les doublons. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"accountId", "statementMonth"}))
public class Releve {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String accountId;
    // Format AAAA-MM
    @Column(nullable = false, length = 7)
    private String statementMonth;
    private Long customerId;
    private String accountType;
    @Column(precision = 19, scale = 2)
    private BigDecimal openingBalance;
    @Column(precision = 19, scale = 2)
    private BigDecimal closingBalance;
    @Column(precision = 19, scale = 2)
    private BigDecimal totalCredits;
    @Column(precision = 19, scale = 2)
    private BigDecimal totalDebits;
    private Instant generatedAt;
    @ElementCollection
    @OrderColumn(name = "line_index")
    private List<ReleveLine> lines = new ArrayList<>();

    protected Releve() {
    }

    public Releve(Account account, YearMonth month, StatementFigures figures) {
        this.accountId = account.id();
        this.statementMonth = month.toString();
        this.customerId = account.customerId();
        this.accountType = account.type();
        this.openingBalance = figures.openingBalance();
        this.closingBalance = figures.closingBalance();
        this.totalCredits = figures.totalCredits();
        this.totalDebits = figures.totalDebits();
        this.generatedAt = Instant.now();
        figures.operations().forEach(o ->
                lines.add(new ReleveLine(o.operationDate(), o.type(), o.amount(), o.label())));
    }

    /** Remplace le contenu par celui d'un nouveau calcul du même compte et du même mois. */
    public void refreshFrom(Releve recomputed) {
        this.customerId = recomputed.customerId;
        this.accountType = recomputed.accountType;
        this.openingBalance = recomputed.openingBalance;
        this.closingBalance = recomputed.closingBalance;
        this.totalCredits = recomputed.totalCredits;
        this.totalDebits = recomputed.totalDebits;
        this.generatedAt = recomputed.generatedAt;
        this.lines.clear();
        this.lines.addAll(recomputed.lines);
    }

    public Long getId() { return id; }
    public String getAccountId() { return accountId; }
    public String getStatementMonth() { return statementMonth; }
    public Long getCustomerId() { return customerId; }
    public String getAccountType() { return accountType; }
    public BigDecimal getOpeningBalance() { return openingBalance; }
    public BigDecimal getClosingBalance() { return closingBalance; }
    public BigDecimal getTotalCredits() { return totalCredits; }
    public BigDecimal getTotalDebits() { return totalDebits; }
    public Instant getGeneratedAt() { return generatedAt; }
    public List<ReleveLine> getLines() { return lines; }
}
