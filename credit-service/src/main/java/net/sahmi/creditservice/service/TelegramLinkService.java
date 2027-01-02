package net.sahmi.creditservice.service;

import net.sahmi.creditservice.entities.TelegramLink;
import net.sahmi.creditservice.entities.TelegramLinkCode;
import net.sahmi.creditservice.exceptions.TelegramLinkException;
import net.sahmi.creditservice.repository.TelegramLinkCodeRepository;
import net.sahmi.creditservice.repository.TelegramLinkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class TelegramLinkService {

    static final Duration CODE_VALIDITY = Duration.ofMinutes(5);

    private final SecureRandom random = new SecureRandom();
    private final TelegramLinkCodeRepository codeRepository;
    private final TelegramLinkRepository linkRepository;

    public TelegramLinkService(TelegramLinkCodeRepository codeRepository, TelegramLinkRepository linkRepository) {
        this.codeRepository = codeRepository;
        this.linkRepository = linkRepository;
    }

    // Un nouveau code remplace l'ancien code du client
    @Transactional
    public TelegramLinkCode createCode(String customerId) {
        Instant now = Instant.now();
        codeRepository.deleteOldCodes(customerId, now);
        return codeRepository.save(TelegramLinkCode.builder()
                .code(newCode())
                .customerId(customerId)
                .expiresAt(now.plus(CODE_VALIDITY))
                .build());
    }

    @Transactional
    public void link(String code, Long chatId) {
        // Telegram donne un identifiant négatif aux groupes : tous leurs membres agiraient au nom du client
        if (chatId == null || chatId <= 0) {
            throw new TelegramLinkException("La liaison se fait dans une conversation privée avec le bot");
        }
        // Même message dans tous les cas, pour ne pas aider à deviner un code
        TelegramLinkCode linkCode = Optional.ofNullable(code)
                .flatMap(value -> codeRepository.findByCode(value.strip()))
                .filter(found -> found.getExpiresAt().isAfter(Instant.now()))
                .filter(found -> codeRepository.consume(found.getCode()) == 1)
                .orElseThrow(() -> new TelegramLinkException("Code invalide ou expiré"));

        linkRepository.deleteOldLinks(chatId, linkCode.getCustomerId());
        linkRepository.save(TelegramLink.builder()
                .chatId(chatId)
                .customerId(linkCode.getCustomerId())
                .linkedAt(Instant.now())
                .build());
    }

    @Transactional(readOnly = true)
    public Optional<String> findCustomerId(Long chatId) {
        return linkRepository.findByChatId(chatId).map(TelegramLink::getCustomerId);
    }

    private String newCode() {
        String code;
        do {
            code = "%06d".formatted(random.nextInt(1_000_000));
        } while (codeRepository.existsByCode(code));
        return code;
    }

}
