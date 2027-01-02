package net.sahmi.creditservice.service;

import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.entities.CreditStatus;
import net.sahmi.creditservice.events.CreditEvent;
import net.sahmi.creditservice.exceptions.CreditAlreadyDecidedException;
import net.sahmi.creditservice.exceptions.CreditRequestNotFoundException;
import net.sahmi.creditservice.exceptions.InvalidCreditRequestException;
import net.sahmi.creditservice.repository.CreditRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CreditService {

    static final BigDecimal MIN_AMOUNT = new BigDecimal("1000");
    static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000");
    static final int MIN_DURATION_MONTHS = 6;
    static final int MAX_DURATION_MONTHS = 120;
    static final int MAX_REASON_LENGTH = 2000;

    private final CreditRequestRepository creditRequestRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CreditService(CreditRequestRepository creditRequestRepository, ApplicationEventPublisher eventPublisher) {
        this.creditRequestRepository = creditRequestRepository;
        this.eventPublisher = eventPublisher;
    }

    // customerId vient du token ou de la liaison Telegram, jamais de la saisie du client
    @Transactional
    public CreditRequest submit(String customerId, BigDecimal amount, Integer durationMonths, Channel channel) {
        check(customerId != null && !customerId.isBlank(), "Le client est obligatoire");
        check(channel != null, "Le canal est obligatoire");
        check(amount != null && amount.compareTo(MIN_AMOUNT) >= 0 && amount.compareTo(MAX_AMOUNT) <= 0,
                "Le montant doit être entre " + MIN_AMOUNT + " et " + MAX_AMOUNT);
        check(amount.stripTrailingZeros().scale() <= 2, "Le montant doit avoir deux décimales au maximum");
        check(durationMonths != null && durationMonths >= MIN_DURATION_MONTHS && durationMonths <= MAX_DURATION_MONTHS,
                "La durée doit être entre " + MIN_DURATION_MONTHS + " et " + MAX_DURATION_MONTHS + " mois");

        return saveAndPublish(CreditRequest.builder()
                .reference(newReference())
                .customerId(customerId)
                .amount(amount)
                .durationMonths(durationMonths)
                .channel(channel)
                .status(CreditStatus.PENDING)
                .requestedAt(Instant.now())
                .build());
    }

    @Transactional
    public CreditRequest decide(String reference, CreditStatus decision, String reason) {
        check(decision == CreditStatus.ACCEPTED || decision == CreditStatus.REFUSED,
                "La décision doit être ACCEPTED ou REFUSED");
        check(reason != null && !reason.isBlank(), "Le motif est obligatoire");
        check(reason.strip().length() <= MAX_REASON_LENGTH,
                "Le motif ne doit pas dépasser " + MAX_REASON_LENGTH + " caractères");

        CreditRequest creditRequest = findByReference(reference);
        if (creditRequest.getStatus() != CreditStatus.PENDING) {
            throw new CreditAlreadyDecidedException(reference);
        }
        creditRequest.setStatus(decision);
        creditRequest.setReason(reason.strip());
        creditRequest.setDecidedAt(Instant.now());
        return saveAndPublish(creditRequest);
    }

    @Transactional(readOnly = true)
    public CreditRequest findByReference(String reference) {
        return creditRequestRepository.findByReference(reference)
                .orElseThrow(() -> new CreditRequestNotFoundException(reference));
    }

    // Même réponse si la demande n'existe pas ou si elle est à un autre client : on ne révèle rien
    @Transactional(readOnly = true)
    public CreditRequest findByReferenceForCustomer(String reference, String customerId) {
        return creditRequestRepository.findByReference(reference)
                .filter(creditRequest -> creditRequest.getCustomerId().equals(customerId))
                .orElseThrow(() -> new CreditRequestNotFoundException(reference));
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> findByCustomer(String customerId) {
        return creditRequestRepository.findByCustomerIdOrderByRequestedAtDesc(customerId);
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> findAll() {
        return creditRequestRepository.findAll(Sort.by(Sort.Direction.DESC, "requestedAt"));
    }

    // CreditEventPublisher enregistre l'événement avec la demande, puis l'envoie à Kafka
    private CreditRequest saveAndPublish(CreditRequest creditRequest) {
        CreditRequest saved = creditRequestRepository.save(creditRequest);
        eventPublisher.publishEvent(CreditEvent.from(saved));
        return saved;
    }

    private String newReference() {
        return "CR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    private void check(boolean valid, String message) {
        if (!valid) throw new InvalidCreditRequestException(message);
    }

}
