package dev.anwarelouardini.ebankservice.repository;

import dev.anwarelouardini.ebankservice.entities.Operation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OperationRepository extends JpaRepository<Operation, Long> {

    // start est inclus, end est exclu
    @Query("""
            select o from Operation o
            where o.accountId = :accountId and o.operationDate >= :start and o.operationDate < :end
            order by o.operationDate, o.id
            """)
    List<Operation> findInPeriod(@Param("accountId") String accountId,
                                 @Param("start") LocalDateTime start,
                                 @Param("end") LocalDateTime end);
}
