package net.sahmi.creditservice.repository;

import net.sahmi.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    Optional<CreditRequest> findByReference(String reference);
    List<CreditRequest> findByCustomerIdOrderByRequestedAtDesc(String customerId);
}
