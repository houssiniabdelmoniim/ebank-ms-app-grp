package org.example.relevesservice.batch;

import org.example.relevesservice.entities.Releve;
import org.example.relevesservice.repository.ReleveRepository;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.stereotype.Component;

/** Enregistre les relevés. Si celui du compte et du mois existe déjà, il est mis à jour. */
@Component
public class ReleveWriter implements ItemWriter<Releve> {
    private final ReleveRepository repository;

    public ReleveWriter(ReleveRepository repository) {
        this.repository = repository;
    }

    @Override
    public void write(Chunk<? extends Releve> chunk) {
        for (Releve releve : chunk) {
            repository.findByAccountIdAndStatementMonth(releve.getAccountId(), releve.getStatementMonth())
                    .ifPresentOrElse(existing -> existing.refreshFrom(releve), () -> repository.save(releve));
        }
    }
}
