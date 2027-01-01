package dev.anwarelouardini.ebankservice.config;

import dev.anwarelouardini.ebankservice.entities.BankAccount;
import dev.anwarelouardini.ebankservice.entities.Operation;
import dev.anwarelouardini.ebankservice.entities.OperationType;
import dev.anwarelouardini.ebankservice.repository.BankAccountRepository;
import dev.anwarelouardini.ebankservice.repository.OperationRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Random;

/**
 * Comptes de démo et leurs opérations : les 3 derniers mois complets et le mois en cours.
 * La base est en mémoire, donc tout est recréé à chaque démarrage. Les identifiants
 * (CPT-client-numéro) et les montants d'un mois donné restent les mêmes, pour que les relevés
 * déjà enregistrés par releves-service pointent toujours vers un compte existant.
 */
@Component
public class DemoDataInitializer implements CommandLineRunner {
    private static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    private static final int CUSTOMERS = 3;
    private static final int ACCOUNTS_PER_CUSTOMER = 5;
    private static final int PAST_MONTHS = 3;

    private final BankAccountRepository bankAccountRepository;
    private final OperationRepository operationRepository;

    public DemoDataInitializer(BankAccountRepository bankAccountRepository, OperationRepository operationRepository) {
        this.bankAccountRepository = bankAccountRepository;
        this.operationRepository = operationRepository;
    }

    @Override
    public void run(String... args) {
        if (bankAccountRepository.count() > 0) return;

        LocalDateTime now = LocalDateTime.now(ZONE);
        YearMonth firstMonth = YearMonth.from(now).minusMonths(PAST_MONTHS);
        Date createdAt = Date.from(firstMonth.atDay(1).atStartOfDay(ZONE).toInstant());

        for (int customer = 1; customer <= CUSTOMERS; customer++) {
            for (int number = 1; number <= ACCOUNTS_PER_CUSTOMER; number++) {
                String accountId = "CPT-" + customer + "-" + number;
                boolean current = number % 2 == 1;
                List<Operation> operations = operations(accountId, current, firstMonth, now);

                // Le solde est la somme des opérations : les relevés tombent juste
                BigDecimal balance = operations.stream()
                        .map(o -> o.getType() == OperationType.CREDIT ? o.getAmount() : o.getAmount().negate())
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                bankAccountRepository.save(BankAccount.builder()
                        .id(accountId)
                        .createdAt(createdAt)
                        .type(current ? "CURRENT-ACCOUNT" : "SAVING-ACCOUNT")
                        .balance(balance.doubleValue())
                        .customerId((long) customer)
                        .build());
                operationRepository.saveAll(operations);
            }
        }
    }

    private List<Operation> operations(String accountId, boolean current, YearMonth firstMonth, LocalDateTime now) {
        List<Operation> operations = new ArrayList<>();
        add(operations, accountId, firstMonth.atDay(1), OperationType.CREDIT, amount(new Random(accountId.hashCode()), 1000, 5000), "Dépôt initial", now);

        for (YearMonth month = firstMonth; !month.isAfter(YearMonth.from(now)); month = month.plusMonths(1)) {
            // Graine fixe : un mois donné produit toujours les mêmes montants
            Random random = new Random((accountId + month).hashCode());
            if (current) {
                add(operations, accountId, month.atDay(2), OperationType.CREDIT, amount(random, 6000, 12000), "Virement salaire", now);
                add(operations, accountId, month.atDay(5), OperationType.DEBIT, amount(random, 2500, 3500), "Loyer", now);
                add(operations, accountId, month.atDay(12), OperationType.DEBIT, amount(random, 300, 900), "Courses", now);
                add(operations, accountId, month.atDay(18), OperationType.DEBIT, amount(random, 200, 1000), "Retrait GAB", now);
                add(operations, accountId, month.atDay(25), OperationType.DEBIT, amount(random, 150, 450), "Facture électricité", now);
            } else {
                add(operations, accountId, month.atDay(3), OperationType.CREDIT, amount(random, 500, 2000), "Virement épargne", now);
                add(operations, accountId, month.atDay(20), OperationType.DEBIT, amount(random, 100, 400), "Retrait épargne", now);
            }
        }
        return operations;
    }

    private void add(List<Operation> operations, String accountId, LocalDate day, OperationType type,
                     BigDecimal amount, String label, LocalDateTime now) {
        LocalDateTime date = day.atTime(10, 0);
        if (date.isAfter(now)) return;
        operations.add(Operation.builder()
                .accountId(accountId).operationDate(date).type(type).amount(amount).label(label)
                .build());
    }

    private BigDecimal amount(Random random, int min, int max) {
        return BigDecimal.valueOf(min * 100L + random.nextInt((max - min) * 100), 2);
    }
}
