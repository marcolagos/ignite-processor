package com.ignite.processor.parser.helper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.concurrent.TimeUnit;

public class PythonExecutor {

    private static final Logger logger = LoggerFactory.getLogger(PythonExecutor.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static String executePythonScript(String scriptPath, String filePath, int timeoutSeconds)
            throws IOException, InterruptedException {
        return executePythonScript(scriptPath, filePath, timeoutSeconds, new File(System.getProperty("user.dir")));
    }

    public static String executePythonScript(String scriptPath, String filePath, int timeoutSeconds, File workingDir)
            throws IOException, InterruptedException {

        ProcessBuilder processBuilder = new ProcessBuilder("python3", scriptPath, filePath);
        processBuilder.directory(workingDir);
        processBuilder.redirectErrorStream(false);

        logger.debug("Executing Python script: python3 {} {} in directory {}",
                scriptPath, filePath, workingDir.getAbsolutePath());

        Process process = processBuilder.start();

        StringBuilder output = new StringBuilder();
        StringBuilder error = new StringBuilder();

        try (BufferedReader outputReader = new BufferedReader(new InputStreamReader(process.getInputStream()));
             BufferedReader errorReader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {

            String line;
            while ((line = outputReader.readLine()) != null) output.append(line).append("\n");
            while ((line = errorReader.readLine()) != null) error.append(line).append("\n");
        }

        if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new RuntimeException("Python script timed out after " + timeoutSeconds + " seconds");
        }

        int exitCode = process.exitValue();
        String jsonOutput = output.toString().trim();

        if (jsonOutput.isEmpty()) {
            logger.error("Python script returned empty output. Exit code: {}, Error: {}", exitCode, error);
            throw new RuntimeException("Python script returned empty output");
        }

        try {
            JsonNode rootNode = objectMapper.readTree(jsonOutput);
            boolean success = rootNode.path("success").asBoolean(false);

            if (!success) {
                String errorMsg = rootNode.path("error").asText("Unknown error");
                String errorDetails = rootNode.path("error_details").asText("");
                logger.error("Python script failed: {}. Details: {}", errorMsg, errorDetails);
                throw new RuntimeException("Python script failed: " + errorMsg);
            }

            String text = rootNode.path("text").asText("");
            JsonNode metadata = rootNode.path("metadata");
            if (metadata != null && !metadata.isNull()) {
                logger.info("Python script metadata: {}", metadata.toString());
            }

            return text;

        } catch (Exception e) {
            logger.error("Failed to parse Python script output as JSON: {}", jsonOutput);
            throw new RuntimeException("Failed to parse Python script output", e);
        }
    }
}
