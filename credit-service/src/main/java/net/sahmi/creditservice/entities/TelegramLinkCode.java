package net.sahmi.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

// Code à usage unique : supprimé dès qu'il est utilisé ou remplacé par un nouveau
@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TelegramLinkCode {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String code;
    @Column(nullable = false, unique = true)
    private String customerId;
    @Column(nullable = false)
    private Instant expiresAt;
}
