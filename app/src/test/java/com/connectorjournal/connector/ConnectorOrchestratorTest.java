package com.connectorjournal.connector;

import com.connectorjournal.connector.checkpoint.CommitHandler;
import com.connectorjournal.connector.checkpoint.FileSystemCommitHandler;
import com.connectorjournal.connector.client.ConnectorJournalClient;
import com.connectorjournal.connector.config.ConnectorConfig;
import com.connectorjournal.connector.fetcher.Fetcher;
import com.connectorjournal.connector.fetcher.impl.CommentFetcher;
import com.connectorjournal.connector.fetcher.impl.PostFetcher;
import com.connectorjournal.connector.fetcher.impl.UserFetcher;
import com.connectorjournal.connector.ratelimit.RateLimiter;
import com.connectorjournal.connector.ratelimit.TokenBucketRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

class ConnectorOrchestratorTest {
    @TempDir
    Path tempDir;

    private ConnectorConfig config;

    @BeforeEach
    void setUp() {
        Path checkpointFile = tempDir.resolve("checkpoint.json");
        config = new ConnectorConfig("https://dummyjson.com/", 60, checkpointFile.toString(), 5, 100);
    }

    @Test
    void orchestrator_shouldRun() {
        CommitHandler commitHandler = new FileSystemCommitHandler(config.checkpointPath());
        ConnectorJournalClient client = new ConnectorJournalClient(config.baseUrl());
        RateLimiter rateLimiter = new TokenBucketRateLimiter(config.rateLimit());
        List<Fetcher> fetchers = List.of(
                new PostFetcher(client, rateLimiter, config.maxRetries(), config.batchSize()),
                new CommentFetcher(client, rateLimiter, config.maxRetries(), config.batchSize()),
                new UserFetcher(client, rateLimiter, config.maxRetries(), config.batchSize())
        );
        ConnectorOrchestrator orchestrator = new ConnectorOrchestrator(fetchers, commitHandler);
        orchestrator.run();
    }
}