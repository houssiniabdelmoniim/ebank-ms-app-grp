package net.sahmi.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(indexes = @Index(columnList = "customerId"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CreditRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String reference;
    // Identifiant du client dans Keycloak (sub du token)
    @Column(nullable = false)
    private String customerId;
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false)
    private Integer durationMonths;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditStatus status;
    // Motif de la décision, vide tant que la demande est en attente
    @Column(length = 2000)
    private String reason;
    @Column(nullable = false)
    private Instant requestedAt;
    private Instant decidedAt;
    // Empêche deux conseillers de traiter la même demande en même temps
    @Version
    private Long version;
}
