package fr.abes.sudoc.indexation_sujet_batch.config;

import javax.sql.DataSource;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JdbcCursorItemReader;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import fr.abes.sudoc.indexation_sujet_batch.model.CsvRecord;
import fr.abes.sudoc.indexation_sujet_batch.processor.DeduplicateNoticesProcessor;
import fr.abes.sudoc.indexation_sujet_batch.takslet.CleanOutputFilesTasklet;
import fr.abes.sudoc.indexation_sujet_batch.takslet.UploadCsvFileTasklet;

@Configuration
@EnableBatchProcessing
public class BatchConfig {

        // ======================
        // 1. TRANSACTION MANAGER (H2 pour les métadonnées Spring Batch)
        // ======================
        @Bean
        public PlatformTransactionManager transactionManager(DataSource dataSource) {
                return new DataSourceTransactionManager(dataSource);
        }

        // ======================
        // 2. JDBC TEMPLATE ORACLE (pour les requêtes métiers)
        // ======================

        @Bean("oracleJdbcTemplate")
        @Profile("!test")
        @Primary
        public JdbcTemplate oracleJdbcTemplate(@Qualifier("oracleDataSource") DataSource oracleDataSource) {
                return new JdbcTemplate(oracleDataSource);
        }

        // ======================
        // JOBS
        // ======================

        @Bean
        public Job noticeExportInitJob(
                        JobRepository jobRepository,
                        @Qualifier("exportNoticesStep") Step exportNoticesStep,
                        @Qualifier("deduplicateNoticesStep") Step deduplicateCsvStep,
                        @Qualifier("cleanOutputFilesStep") Step cleanOutputFilesStep,
                        @Qualifier("uploadCsvFileStep") Step uploadCsvFileStep) {

                return new JobBuilder("noticeExportInitJob", jobRepository)
                                .start(cleanOutputFilesStep)
                                .next(exportNoticesStep)
                                .next(deduplicateCsvStep)
                                .next(uploadCsvFileStep)
                                .build();
        }

        @Bean
        public Job noticeExportUpdateJob(
                        JobRepository jobRepository,
                        @Qualifier("exportNoticeWorkerStep") Step exportNoticeWorkerStep,
                        @Qualifier("deduplicateNoticesStep") Step deduplicateCsvStep,
                        @Qualifier("cleanOutputFilesStep") Step cleanOutputFilesStep,
                        @Qualifier("uploadCsvFileStep") Step uploadCsvFileStep) {

                return new JobBuilder("noticeExportUpdateJob", jobRepository)
                                .start(cleanOutputFilesStep)
                                .next(exportNoticeWorkerStep)
                                .next(deduplicateCsvStep)
                                .next(uploadCsvFileStep)
                                .build();
        }

        public Job utilsCsvCreationJob(
                        JobRepository jobRepository,
                        @Qualifier("createRameauParentsCsvStep") Step createRameauParentsCsvStep,
                        @Qualifier("???") Step deduplicateCsvStep,
                        @Qualifier("???") Step cleanOutputFilesStep,
                        @Qualifier("???") Step uploadCsvFileStep) {

                return new JobBuilder("utilsCsvCreationJob", jobRepository)
                                .start(createRameauParentsCsvStep)
                                .next(cleanOutputFilesStep)
                                .next(deduplicateCsvStep)
                                .next(uploadCsvFileStep)
                                .build();
        }

        // ======================
        // STEPS
        // ======================

        // step worker (celui qui read et write)
        @Bean
        public Step exportNoticeWorkerStep(
                        JobRepository jobRepository,
                        PlatformTransactionManager transactionManager,
                        JdbcCursorItemReader<CsvRecord> noticeReader,
                        FlatFileItemWriter<CsvRecord> csvWriter) {

                return new StepBuilder("exportNoticeWorkerStep", jobRepository)
                                .<CsvRecord, CsvRecord>chunk(
                                                1000,
                                                transactionManager)
                                .reader(noticeReader)
                                // pas besoin de processor ici, puisqu'il n'y a pas de traitement entre l'entrée
                                // et la sortie
                                .writer(csvWriter)
                                .build();
        }

        

    // step "chef d'orchestre", qui lance le step de lecture et d'écriture plusieurs fois mais sur différentes partitions
    @Bean
    public Step exportNoticesStep(
            JobRepository jobRepository,
            @Qualifier("exportNoticeWorkerStep") Step exportNoticeWorkerStep,
            Partitioner noticePartitioner) {

        return new StepBuilder("exportNoticesStep", jobRepository)
                .partitioner(
                        "exportNoticesWorkerStep",
                        noticePartitioner
                )
                .step(exportNoticeWorkerStep)
                .gridSize(1)
                .build();
    }

    

    // step qui supprime les doublons du fichier
    @Bean
    public Step deduplicateNoticesStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        FlatFileItemReader<CsvRecord> deduplicationReader,
        DeduplicateNoticesProcessor processor,
        @Qualifier("deduplicationCsvWriter") FlatFileItemWriter<CsvRecord> deduplicatedCsvWriter) {

        return new StepBuilder(
                "deduplicateNoticesStep",
                jobRepository
        )
        .<CsvRecord, CsvRecord>chunk(
                1000,
                transactionManager
        )
        .reader(deduplicationReader)
        .processor(processor)
        .writer(deduplicatedCsvWriter)
        .build();
    }




    // step de départ qui supprime les fichiers de travail de l'exécution précédente
    @Bean
    public Step cleanOutputFilesStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            CleanOutputFilesTasklet tasklet) {

        return new StepBuilder("cleanOutputFilesStep", jobRepository)
                .tasklet(tasklet, transactionManager)
                .build();
    }



    // step final qui envoie un POST sur l'endpoint de l'API (pour prévenir que le batch est terminé et que les csv sont disponibles)
    @Bean
    public Step uploadCsvFileStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            UploadCsvFileTasklet uploadCsvFileTasklet) {

        return new StepBuilder("uploadCsvFileStep", jobRepository)
                .tasklet(uploadCsvFileTasklet, transactionManager)
                .build();
    }

    //Crée le fichier csv qui associe chaque mot-clé rameau à son parent
    @Bean
    public Step createRameauParentsCsvStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            JdbcCursorItemReader<CsvRecord> noticeReader,
            FlatFileItemWriter<CsvRecord> csvWriter) {

        return new StepBuilder("exportNoticeWorkerStep", jobRepository)
                .<CsvRecord, CsvRecord>chunk(
                        1000,
                        transactionManager)
                .reader(noticeReader)
                // pas besoin de processor ici, puisqu'il n'y a pas de traitement entre l'entrée
                // et la sortie
                .writer(csvWriter)
                .build();
    }

}