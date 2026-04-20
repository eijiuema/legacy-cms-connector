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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Properties;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        String configFile = args.length > 0 ? args[0] : "config.properties";

        try {
            ConnectorConfig config = getConnectorConfig(configFile);
            ConnectorJournalClient client = new ConnectorJournalClient(config.baseUrl());
            RateLimiter rateLimiter = new TokenBucketRateLimiter(config.rateLimit());
            ConnectorOrchestrator orchestrator = getConnectorOrchestrator(config, client, rateLimiter);
            orchestrator.run();

            rateLimiter.shutdown();
        } catch (IOException e) {
            logger.error("Failed to load config file {}: {}", configFile, e.getMessage());
            System.exit(1);
        }
    }

    private static ConnectorOrchestrator getConnectorOrchestrator(ConnectorConfig config, ConnectorJournalClient client, RateLimiter rateLimiter) {
        CommitHandler commitHandler = new FileSystemCommitHandler(config.checkpointPath());

        List<Fetcher> fetchers = List.of(
                new PostFetcher(client, rateLimiter, config.maxRetries(), config.batchSize()),
                new CommentFetcher(client, rateLimiter, config.maxRetries(), config.batchSize()),
                new UserFetcher(client, rateLimiter, config.maxRetries(), config.batchSize())
        );

        return new ConnectorOrchestrator(fetchers, commitHandler);
    }

    private static ConnectorConfig getConnectorConfig(String configFile) throws IOException {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(configFile)) {
            props.load(fis);
        }

        String baseUrl = props.getProperty("baseUrl");
        int rateLimit = Integer.parseInt(props.getProperty("rateLimit"));
        String checkpointPath = props.getProperty("checkpointPath");
        int maxRetries = Integer.parseInt(props.getProperty("maxRetries", "5"));
        int batchSize = Integer.parseInt(props.getProperty("batchSize", "100"));

        return new ConnectorConfig(baseUrl, rateLimit, checkpointPath, maxRetries, batchSize);
    }
}