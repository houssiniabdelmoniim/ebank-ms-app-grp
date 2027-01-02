package net.sahmi.creditservice.repository;

import net.sahmi.creditservice.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, Long> {
    Optional<TelegramLinkCode> findByCode(String code);
    boolean existsByCode(String code);

    @Modifying
    @Query("delete from TelegramLinkCode c where c.customerId = :customerId or c.expiresAt <= :now")
    void deleteOldCodes(String customerId, Instant now);

    // Renvoie 0 si le code a déjà été utilisé entre-temps
    @Modifying
    @Query("delete from TelegramLinkCode c where c.code = :code")
    int consume(String code);
}
