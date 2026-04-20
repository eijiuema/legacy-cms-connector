package com.connectorjournal.connector.checkpoint;

import com.connectorjournal.connector.Document;
import com.connectorjournal.connector.config.ConnectorConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileSystemCommitHandlerTest {
    @TempDir
    Path tempDir;

    private ConnectorConfig config;

    @BeforeEach
    void setUp() {
        Path checkpointFile = tempDir.resolve("checkpoint.json");
        config = new ConnectorConfig("http://localhost:8080", 60, checkpointFile.toString(), 5, 100);
    }

    @Test
    void fileSystemCommitHandler_shouldWriteAndLoadCheckpoint() {
        CommitHandler commitHandler = new FileSystemCommitHandler(config.checkpointPath());
        List<Document> docs = List.of(new Document("1", "test", java.util.Map.of()));

        commitHandler.commitCheckpoint("post", docs, "100");
        String loaded = commitHandler.loadCheckpoint("post");

        assertEquals("100", loaded);
    }

    @Test
    void fileSystemCommitHandler_shouldHandleNullCheckpoint() {
        CommitHandler commitHandler = new FileSystemCommitHandler(config.checkpointPath());
        List<Document> docs = List.of();

        commitHandler.commitCheckpoint("post", docs, null);
        String loaded = commitHandler.loadCheckpoint("post");

        assertEquals("", loaded);
    }

    @Test
    void fileSystemCommitHandler_shouldReturnNullWhenNoCheckpoint() {
        CommitHandler commitHandler = new FileSystemCommitHandler(config.checkpointPath());

        String loaded = commitHandler.loadCheckpoint("post");

        assertNull(loaded);
    }

    @Test
    void fileSystemCommitHandler_shouldHandleMultipleFetchers() {
        CommitHandler commitHandler = new FileSystemCommitHandler(config.checkpointPath());
        List<Document> docs = List.of(new Document("1", "test", java.util.Map.of()));

        commitHandler.commitCheckpoint("post", docs, "100");
        commitHandler.commitCheckpoint("comment", docs, "50");

        assertEquals("100", commitHandler.loadCheckpoint("post"));
        assertEquals("50", commitHandler.loadCheckpoint("comment"));
    }
}