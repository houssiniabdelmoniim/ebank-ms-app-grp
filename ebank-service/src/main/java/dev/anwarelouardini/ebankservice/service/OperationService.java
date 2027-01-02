package dev.anwarelouardini.ebankservice.service;

import dev.anwarelouardini.ebankservice.entities.Operation;
import dev.anwarelouardini.ebankservice.repository.BankAccountRepository;
import dev.anwarelouardini.ebankservice.repository.OperationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OperationService {
    private static final LocalDateTime MIN = LocalDateTime.of(1900, 1, 1, 0, 0);
    private static final LocalDateTime MAX = LocalDateTime.of(9999, 1, 1, 0, 0);

    private final OperationRepository operationRepository;
    private final BankAccountRepository bankAccountRepository;

    public OperationService(OperationRepository operationRepository, BankAccountRepository bankAccountRepository) {
        this.operationRepository = operationRepository;
        this.bankAccountRepository = bankAccountRepository;
    }

    /** Opérations du compte, de from à to inclus. Une borne absente n'est pas appliquée. */
    public List<Operation> findByAccount(String accountId, LocalDate from, LocalDate to) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'to' is before 'from'");
        }
        if (!bankAccountRepository.existsById(accountId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bank account with id " + accountId + " not found");
        }
        return operationRepository.findInPeriod(accountId,
                from == null ? MIN : from.atStartOfDay(),
                to == null ? MAX : to.plusDays(1).atStartOfDay());
    }
}
