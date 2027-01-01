package org.example.relevesservice.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobExecutionException;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.UUID;

/** Lance le job : tout seul chaque mois, ou à la demande pour la démo. */
@Component
public class RelevesJobLauncher {
    private static final Logger log = LoggerFactory.getLogger(RelevesJobLauncher.class);

    public record Result(String month, String status, long written) {
    }

    private final JobOperator jobOperator;
    private final Job relevesJob;
    private final ZoneId zone;

    public RelevesJobLauncher(JobOperator jobOperator, Job relevesJob, @Value("${releves.zone}") String zone) {
        this.jobOperator = jobOperator;
        this.relevesJob = relevesJob;
        this.zone = ZoneId.of(zone);
    }

    public YearMonth previousMonth() {
        return YearMonth.now(zone).minusMonths(1);
    }

    @Scheduled(cron = "${releves.cron}", zone = "${releves.zone}")
    public void runMonthly() {
        run(previousMonth());
    }

    // synchronized : deux lancements simultanés se suivent au lieu d'écrire les mêmes relevés
    public synchronized Result run(YearMonth month) {
        if (month.isAfter(previousMonth())) {
            throw new IllegalArgumentException("Le mois " + month + " n'est pas terminé");
        }
        // runId rend chaque lancement unique : Spring Batch refuse sinon de refaire un mois déjà
        // traité. Les doublons sont évités par ReleveWriter et par la contrainte unique.
        var parameters = new JobParametersBuilder()
                .addString("month", month.toString())
                .addString("runId", UUID.randomUUID().toString())
                .toJobParameters();
        try {
            JobExecution execution = jobOperator.start(relevesJob, parameters);
            long written = execution.getStepExecutions().stream().mapToLong(StepExecution::getWriteCount).sum();
            log.info("Relevés {} : {}, {} écrits", month, execution.getStatus(), written);
            return new Result(month.toString(), execution.getStatus().name(), written);
        } catch (JobExecutionException e) {
            throw new IllegalStateException("Impossible de lancer le job des relevés", e);
        }
    }
}
