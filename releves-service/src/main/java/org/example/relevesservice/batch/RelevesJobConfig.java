package org.example.relevesservice.batch;

import org.example.relevesservice.entities.Releve;
import org.example.relevesservice.model.Account;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class RelevesJobConfig {

    @Bean
    public Step relevesStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
                            AccountReader reader, ReleveProcessor processor, ReleveWriter writer) {
        return new StepBuilder("relevesStep", jobRepository)
                .<Account, Releve>chunk(10)
                .transactionManager(transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    public Job relevesJob(JobRepository jobRepository, Step relevesStep) {
        return new JobBuilder("relevesJob", jobRepository).start(relevesStep).build();
    }
}
