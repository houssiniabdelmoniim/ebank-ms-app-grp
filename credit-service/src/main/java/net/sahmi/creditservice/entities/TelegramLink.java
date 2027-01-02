package net.sahmi.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

// Un client a un seul Telegram, et un Telegram appartient à un seul client
@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TelegramLink {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private Long chatId;
    @Column(nullable = false, unique = true)
    private String customerId;
    @Column(nullable = false)
    private Instant linkedAt;
}
