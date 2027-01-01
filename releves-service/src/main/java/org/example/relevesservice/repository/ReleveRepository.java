package org.example.relevesservice.repository;

import org.example.relevesservice.entities.Releve;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReleveRepository extends JpaRepository<Releve, Long> {

    Optional<Releve> findByAccountIdAndStatementMonth(String accountId, String statementMonth);

    List<Releve> findByCustomerIdOrderByStatementMonthDescAccountIdAsc(Long customerId);

    Optional<Releve> findByIdAndCustomerId(Long id, Long customerId);
}
