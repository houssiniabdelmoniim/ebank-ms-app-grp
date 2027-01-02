package net.sahmi.creditservice.repository;

import net.sahmi.creditservice.entities.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {
    Optional<TelegramLink> findByChatId(Long chatId);

    @Modifying
    @Query("delete from TelegramLink l where l.chatId = :chatId or l.customerId = :customerId")
    void deleteOldLinks(Long chatId, String customerId);
}
