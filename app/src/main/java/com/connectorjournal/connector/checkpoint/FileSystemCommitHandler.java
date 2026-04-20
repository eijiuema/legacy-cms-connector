package com.connectorjournal.connector.checkpoint;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.connectorjournal.connector.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FileSystemCommitHandler implements CommitHandler {
    private static final Logger logger = LoggerFactory.getLogger(FileSystemCommitHandler.class);

    private final Path checkpointPath;
    private final ObjectMapper objectMapper;

    public FileSystemCommitHandler(String checkpointPath) {
        this.checkpointPath = Path.of(checkpointPath);
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public void commitCheckpoint(String fetcherId, List<Document> documents, String checkpoint) {
        try {
            Map<String, String> checkpoints = loadAllCheckpoints();
            checkpoints.put(fetcherId, checkpoint == null ? "" : checkpoint);
            String json = objectMapper.writeValueAsString(checkpoints);
            Files.writeString(checkpointPath, json);
            logger.info("Committed checkpoint for fetcher {}: {}", fetcherId, checkpoint);
        } catch (IOException e) {
            logger.error("Failed to commit checkpoint to {}: {}", checkpointPath, e.getMessage());
            throw new RuntimeException("Failed to commit checkpoint", e);
        }
    }

    @Override
    public String loadCheckpoint(String fetcherId) {
        try {
            if (!Files.exists(checkpointPath)) {
                return null;
            }
            Map<String, String> checkpoints = loadAllCheckpoints();
            return checkpoints.get(fetcherId);
        } catch (IOException e) {
            logger.warn("Failed to load checkpoint for fetcher {}: {}", fetcherId, e.getMessage());
            return null;
        }
    }

    private Map<String, String> loadAllCheckpoints() throws IOException {
        if (!Files.exists(checkpointPath)) {
            return new HashMap<>();
        }
        String content = Files.readString(checkpointPath);
        if (content.isBlank()) {
            return new HashMap<>();
        }
        Map<String, String> result = objectMapper.readValue(content, new TypeReference<>() {});
        return result != null ? result : new HashMap<>();
    }
}