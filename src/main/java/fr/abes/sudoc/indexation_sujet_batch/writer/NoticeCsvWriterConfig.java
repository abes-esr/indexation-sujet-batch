package fr.abes.sudoc.indexation_sujet_batch.writer;

import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.FileSystemResource;

import fr.abes.sudoc.indexation_sujet_batch.model.CsvRecord;
import fr.abes.sudoc.indexation_sujet_batch.utils.FilenameUtils;

@Configuration
public class NoticeCsvWriterConfig {

    @Autowired 
    FilenameUtils filenameUtils;


    @Bean
    @StepScope
    @Primary 
    public FlatFileItemWriter<CsvRecord> noticeCsvWriter(
        @Value("#{jobParameters['outputFilename']}") String filename
    ) {
        return createCsvWriter(
            "noticeCsvWriter",
            filenameUtils.getDoublonFilePath(filename)
        );
    }

    @Bean
    @StepScope
    public FlatFileItemWriter<CsvRecord> deduplicationCsvWriter(
        @Value("#{jobParameters['outputFilename']}") String filename
    ) {
        return createCsvWriter(
            "deduplicationCsvWriter",
            filenameUtils.getOutputFilePath(filename)
        );
    }




    private FlatFileItemWriter<CsvRecord> createCsvWriter(
            String name, String filename) {
        
        FlatFileItemWriter<CsvRecord> writer = new FlatFileItemWriter<>();
        writer.setName(name);
        writer.setResource(new FileSystemResource(filename));
        writer.setAppendAllowed(true);
        writer.setLineAggregator(CsvRecord::toCsvLine);
        writer.setHeaderCallback(w ->
            w.write("ppn\tthese\ttitre\tresume\trameau\tlangue")
        );

        return writer;
    }

}
