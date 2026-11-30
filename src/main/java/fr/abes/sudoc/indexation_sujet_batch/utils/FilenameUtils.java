package fr.abes.sudoc.indexation_sujet_batch.utils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component 
public class FilenameUtils {

    @Value("${app.batch.action}")
    private String action;

    @Value("${app.batch.output-filename}")
    private String outputFilename;

    @Value("${app.batch.output-directory}")
    private String outputDirectory;
    
    
    
    
    public String getOutputFilePath() {
        return getOutputFilePath(null);
    }

    public String getOutputFilePath(String customFilename) {
        String filename = resolveFilename(customFilename);
        return outputDirectory + "/" + filename + "_" + action + ".csv";
    }





    public String getDoublonFilePath() {
        return getDoublonFilePath(null);
    }

    public String getDoublonFilePath(String customFilename) {
        String filename = resolveFilename(customFilename);
        return outputDirectory + "/" + filename + "_doublon.csv";
    }



    

    private String resolveFilename(String customFilename) {
        return (customFilename == null || customFilename.isBlank())
                ? outputFilename
                : customFilename;
    }

}
