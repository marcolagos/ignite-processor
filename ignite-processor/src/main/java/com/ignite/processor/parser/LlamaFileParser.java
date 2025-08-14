package com.ignite.processor.parser;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.common.Constants;
import com.ignite.processor.parser.helper.PythonExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Singleton
public class LlamaFileParser implements FileParser {
    
    private static final Logger logger = LoggerFactory.getLogger(LlamaFileParser.class);
    
    private final String tempDirectory;
    private final String scriptPath;

    @Inject
    public LlamaFileParser() {
        String tempDir = System.getenv(Constants.LLAMA_TEMP_DIR_ENV);
        if (tempDir == null || tempDir.isEmpty()) {
            throw new IllegalStateException(
                "Environment variable " + Constants.LLAMA_TEMP_DIR_ENV + " must be set for LlamaFileParser"
            );
        }
        
        this.tempDirectory = tempDir;
        
        Path tempPath = Paths.get(tempDirectory);
        if (!Files.exists(tempPath)) {
            throw new IllegalStateException(
                "Temp directory does not exist: " + tempDirectory
            );
        }
        if (!Files.isWritable(tempPath)) {
            throw new IllegalStateException(
                "Temp directory is not writable: " + tempDirectory
            );
        }
        
        String projectRoot = System.getProperty("user.dir");
        Path scriptPathCandidate = Paths.get(projectRoot, Constants.LLAMA_PYTHON_SCRIPT);
        
        if (Files.exists(scriptPathCandidate)) {
            this.scriptPath = scriptPathCandidate.toAbsolutePath().toString();
        } else {
            Path jarPath = Paths.get(getClass().getProtectionDomain()
                .getCodeSource().getLocation().getPath());
            Path jarDir = jarPath.getParent();
            scriptPathCandidate = jarDir.resolve(Constants.LLAMA_PYTHON_SCRIPT);
            
            if (Files.exists(scriptPathCandidate)) {
                this.scriptPath = scriptPathCandidate.toAbsolutePath().toString();
            } else {
                throw new IllegalStateException(
                    "Python script not found at: " + Constants.LLAMA_PYTHON_SCRIPT
                );
            }
        }
        
        logger.info("LlamaFileParser initialized with temp dir: {} and script: {}", 
                   tempDirectory, scriptPath);
    }

    @Override
    public String parse(byte[] fileData) {
        if (fileData == null || fileData.length == 0) {
            logger.warn("Empty or null file data provided to Llama parser");
            return "";
        }

        String tempFileName = "llama_" + UUID.randomUUID() + ".tmp";
        Path tempFilePath = Paths.get(tempDirectory, tempFileName);
        
        try {
            logger.debug("Writing {} bytes to temp file: {}", fileData.length, tempFilePath);
            Files.write(tempFilePath, fileData);
            
            String extractedText = PythonExecutor.executePythonScript(scriptPath, tempFilePath.toString(), Constants.LLAMA_PROCESS_TIMEOUT_SECONDS);
            
            logger.debug("Successfully extracted {} characters from file", extractedText.length());
            return extractedText;
            
        } catch (IOException e) {
            logger.error("IO error in LlamaFileParser: {}", e.getMessage());
            throw new RuntimeException("Failed to process file with Llama parser", e);
        } catch (Exception e) {
            logger.error("Unexpected error in LlamaFileParser: {}", e.getMessage());
            throw new RuntimeException("Failed to process file with Llama parser", e);
        } finally {
            // Always attempt to delete temp file
            try {
                if (Files.exists(tempFilePath)) {
                    Files.delete(tempFilePath);
                    logger.debug("Deleted temp file: {}", tempFilePath);
                }
            } catch (IOException e) {
                logger.warn("Failed to delete temp file {}: {}", tempFilePath, e.getMessage());
            }
        }
    }

    @Override
    public FileType getSupportedType() {
        return FileType.UNKNOWN;
    }
}