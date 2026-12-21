package fr.abes.sudoc.indexation_sujet_batch;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.batch.enabled", havingValue = "true")
public class BatchCommandLineRunner implements CommandLineRunner {

    @Autowired
    private JobLauncher jobLauncher;

    @Autowired
    @Qualifier("noticeExportInitJob")
    private Job noticeExportInitJob;

    @Autowired
    @Qualifier("noticeExportUpdateJob")
    private Job noticeExportUpdateJob;

    @Value("${app.batch.action}")
    private String action;

    @Value("${app.batch.output-filename}")
    private String outputFilename;


    @Override
    public void run(String... args) throws Exception {

        JobParameters jobParameters;

        if(action.equals("init")){
            jobParameters = new JobParametersBuilder()
                    .addString("action", action)
                    .addString("sqlFile", "notices_query.sql")
                    .addString("outputFilename", outputFilename)
                    .toJobParameters();

            jobLauncher.run(noticeExportInitJob, jobParameters);
        }

        else{ //mode updtate
            jobParameters = new JobParametersBuilder()
                    .addString("action", action)
                    .addString("sqlFile", "notices_query_update.sql")
                    .addString("outputFilename", outputFilename)
                    .toJobParameters();
            
            jobLauncher.run(noticeExportUpdateJob, jobParameters);

        }


    }
}
