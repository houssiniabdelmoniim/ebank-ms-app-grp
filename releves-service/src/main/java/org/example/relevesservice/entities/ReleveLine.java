package org.example.relevesservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import org.example.relevesservice.model.OperationType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Une opération, copiée dans le relevé : il reste lisible même si ebank-service change. */
@Embeddable
public class ReleveLine {
    private LocalDateTime operationDate;
    @Enumerated(EnumType.STRING)
    private OperationType type;
    @Column(precision = 19, scale = 2)
    private BigDecimal amount;
    private String label;

    protected ReleveLine() {
    }

    public ReleveLine(LocalDateTime operationDate, OperationType type, BigDecimal amount, String label) {
        this.operationDate = operationDate;
        this.type = type;
        this.amount = amount;
        this.label = label;
    }

    public LocalDateTime getOperationDate() { return operationDate; }
    public OperationType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getLabel() { return label; }
}
