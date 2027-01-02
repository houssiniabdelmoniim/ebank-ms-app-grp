package net.sahmi.creditservice.repository;

import net.sahmi.creditservice.entities.PendingEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PendingEventRepository extends JpaRepository<PendingEvent, Long> {
    // Par paquets de 100, pour ne pas tout charger après une longue panne de Kafka
    List<PendingEvent> findTop100ByOrderByIdAsc();
}
