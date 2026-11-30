package fr.abes.sudoc.indexation_sujet_batch.takslet;

import fr.abes.sudoc.indexation_sujet_batch.utils.FilenameUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@StepScope 
public class CleanOutputFilesTasklet implements Tasklet {

 
    private final FilenameUtils filenameUtils;
    private final String filename;

    public CleanOutputFilesTasklet(
            FilenameUtils filenameUtils,
            @Value("#{jobParameters['outputFilename']}") String filename) {
        this.filenameUtils = filenameUtils;
        this.filename = filename;
    }




    @Override
    public RepeatStatus execute(
            StepContribution contribution,
            ChunkContext chunkContext) throws IOException {

        Files.deleteIfExists(Path.of(filenameUtils.getDoublonFilePath(filename)));
        Files.deleteIfExists(Path.of(filenameUtils.getOutputFilePath(filename)));

        return RepeatStatus.FINISHED;
    }
}