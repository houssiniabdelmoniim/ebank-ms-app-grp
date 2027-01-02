package net.sahmi.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

// Événement à envoyer à Kafka : la ligne reste dans la base tant que Kafka ne l'a pas reçu
@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PendingEvent {
    // L'ordre des identifiants est l'ordre d'envoi
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String eventId;
    @Column(nullable = false)
    private String reference;
    @Column(nullable = false)
    private String customerId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditStatus status;
    @Column(length = 2000)
    private String reason;
    @Column(nullable = false)
    private Instant requestedAt;
    @Column(nullable = false)
    private Instant occurredAt;
}
