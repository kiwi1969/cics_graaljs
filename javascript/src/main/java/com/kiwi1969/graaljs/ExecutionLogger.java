package com.kiwi1969.graaljs;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import jakarta.json.Json;
import jakarta.json.JsonObject;

public class ExecutionLogger {

    private static final String LOG_FILE_PATH = System.getProperty("server.output.dir") + "/logs/graaljs_execution.json";

    public static synchronized void logExecution(String apiType, String methodName, String scriptPath, String sourceId, long duration) {
        File logFile = new File(LOG_FILE_PATH);
        
        // Ensure the directory structure exists before writing
        if (logFile.getParentFile() != null) {
            logFile.getParentFile().mkdirs();
        }

        // 1. Build a structured JSON object row programmatically
        JsonObject jsonRow = Json.createObjectBuilder()
            .add("timestamp", Instant.now().toString())
            //.add("recType", "GRAALJS")
            .add("apiType", apiType)   // "REST_API" or "LINK_API"
            .add("method", methodName)
            .add("filePath", scriptPath)
            .add("sourceId", sourceId) // IP Address or Mainframe Program Name
            .add("duration", duration)
            .build();

        // 2. Append the JSON row plus a clean newline directly to the file
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(logFile, true))) {
            writer.write(jsonRow.toString());
            writer.newLine();
        } catch (IOException e) {
            // Fallback to standard error console if the physical disk space is locked
            System.err.println("Failed to write audit json log line: " + e.getMessage());
        }
    }
}
