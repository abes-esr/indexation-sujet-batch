package fr.abes.sudoc.indexation_sujet_batch.config;

import javax.sql.DataSource;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JdbcCursorItemReader;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import fr.abes.sudoc.indexation_sujet_batch.model.CsvRecord;

@Configuration
public class ComparisonBatchTestConfig {

    @Bean("oracleJdbcTemplate")
    @Primary
    @Profile("test")
    public JdbcTemplate oracleJdbcTemplateTest(@Qualifier("testDataSource") DataSource testDataSource) {
        return new JdbcTemplate(testDataSource);
    }

    //********************************************
    // procédure
    //********************************************

    @Bean
    public Job noticeExportJobProcedureTest(
            JobRepository jobRepository,
            @Qualifier("exportNoticeProcedureStep") Step exportNoticeProcedureStep,
            @Qualifier("deduplicateNoticesStep") Step deduplicateCsvStep,
            @Qualifier("cleanOutputFilesStep") Step cleanOutputFilesStep) {

        return new JobBuilder("noticeExportJobProcedureTest", jobRepository)
                .start(cleanOutputFilesStep)
                .next(exportNoticeProcedureStep)
                .next(deduplicateCsvStep)
                .build();
    }

    @Bean
    public Step exportNoticeProcedureStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            @Qualifier("noticeReaderProcedure") JdbcCursorItemReader<CsvRecord> noticeReader,
            FlatFileItemWriter<CsvRecord> csvWriter) {

        return new StepBuilder("exportNoticeProcedureStep", jobRepository)
                .<CsvRecord, CsvRecord>chunk(1000, transactionManager)
                .reader(noticeReader)
                // pas besoin de processor ici, puisqu'il n'y a pas de traitement entre l'entrée
                // et la sortie
                .writer(csvWriter)
                .build();
    }




    //********************************************
    // requête
    //********************************************

    @Bean
    public Job noticeExportJobRequeteTest(
            JobRepository jobRepository,
            @Qualifier("exportNoticeWorkerStepTest") Step exportNoticeWorkerStepTest,
            @Qualifier("deduplicateNoticesStep") Step deduplicateCsvStep,
            @Qualifier("cleanOutputFilesStep") Step cleanOutputFilesStep
        ) {

        return new JobBuilder("noticeExportJobRequeteTest", jobRepository)
                        .start(cleanOutputFilesStep)
                        .next(exportNoticeWorkerStepTest)
                        .next(deduplicateCsvStep)
                        .build();
        }
    

    @Bean
    public Step exportNoticeWorkerStepTest(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        JdbcCursorItemReader<CsvRecord> noticeReader,
        FlatFileItemWriter<CsvRecord> csvWriter) {

        return new StepBuilder("exportNoticeWorkerStepTest", jobRepository)
                    .<CsvRecord, CsvRecord>chunk(
                                    1000,
                                    transactionManager)
                    .reader(noticeReader)
                    .writer(csvWriter)
                    .build();
    }

}