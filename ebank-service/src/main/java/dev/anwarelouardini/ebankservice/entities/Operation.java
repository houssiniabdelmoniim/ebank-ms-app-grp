package dev.anwarelouardini.ebankservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "account_operation", indexes = @Index(columnList = "accountId, operationDate"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @ToString @Builder
public class Operation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String accountId;
    @Column(nullable = false)
    private LocalDateTime operationDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OperationType type;
    // Toujours positif : c'est le type qui donne le sens
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    private String label;
}
