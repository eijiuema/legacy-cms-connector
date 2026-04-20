package com.connectorjournal.connector.fetcher;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.connectorjournal.connector.Document;
import com.connectorjournal.connector.ratelimit.RateLimiter;
import com.connectorjournal.connector.client.ConnectorJournalClient;
import com.connectorjournal.connector.client.HttpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public abstract class Fetcher {
    private static final Logger logger = LoggerFactory.getLogger(Fetcher.class);

    protected final ConnectorJournalClient client;
    protected final ObjectMapper objectMapper;
    protected final RateLimiter rateLimiter;
    protected final int maxRetries;
    protected final int batchSize;

    protected Fetcher(ConnectorJournalClient client, RateLimiter rateLimiter, int maxRetries, int batchSize) {
        this.client = client;
        this.objectMapper = new ObjectMapper();
        this.rateLimiter = rateLimiter;
        this.maxRetries = maxRetries;
        this.batchSize = batchSize;
    }

    public abstract String getEndpointPath();

    public abstract String getResponseKey();

    public abstract String getFetcherId();

    public abstract Document mapToDocument(JsonNode node);

    public FetchResult fetch(String checkpoint) {
        int skip;
        try {
            skip = parseCheckpoint(checkpoint);
        } catch (NumberFormatException e) {
            logger.error("Invalid checkpoint value '{}': {}", checkpoint, e.getMessage());
            return new FetchResult.Failure("Invalid checkpoint: " + checkpoint, e);
        }

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                return doFetch(skip);
            } catch (RateLimitException e) {
                long waitTime = e.getRetryAfterSeconds();
                logger.info("Rate limited, waiting {} seconds before retry", waitTime);
                sleep(waitTime * 1000);
                attempt--;
            } catch (ServerErrorException e) {
                if (attempt == maxRetries) {
                    logger.error("Max retries exceeded for {}: {}", getEndpointPath(), e.getMessage());
                    return new FetchResult.Failure("Server error after " + maxRetries + " retries: " + e.getMessage(), e);
                }
                long delay = calculateBackoff(attempt);
                logger.warn("Server error, retrying after {} ms (attempt {}/{})", delay, attempt + 1, maxRetries);
                sleep(delay);
            }
        }

        return new FetchResult.Failure("Failed after " + maxRetries + " retries", null);
    }

    private FetchResult doFetch(int skip) {
        rateLimiter.acquire();

        HttpResponse<String> response = client.fetch(getEndpointPath(), skip, batchSize);
        int statusCode = response.statusCode();

        if (statusCode == 429) {
            String retryAfter = response.retryAfter();
            long seconds = retryAfter != null ? Long.parseLong(retryAfter) : 60;
            throw new RateLimitException("Rate limited", seconds);
        }

        if (statusCode >= 500) {
            throw new ServerErrorException("Server returned " + statusCode);
        }

        if (statusCode != 200) {
            return new FetchResult.Failure("Unexpected status code: " + statusCode, null);
        }

        try {
            JsonNode rootNode = objectMapper.readTree(response.body());
            JsonNode recordsNode = rootNode.get(getResponseKey());

            if (recordsNode == null || !recordsNode.isArray()) {
                return new FetchResult.Success(List.of(), null);
            }

            List<Document> documents = new ArrayList<>();
            for (JsonNode node : recordsNode) {
                documents.add(mapToDocument(node));
            }

            String newCheckpoint = documents.isEmpty() ? null : String.valueOf(skip + documents.size());

            if (documents.isEmpty()) {
                return new FetchResult.Success(List.of(), null);
            }

            return new FetchResult.Success(documents, newCheckpoint);
        } catch (JsonProcessingException e) {
            logger.error("Failed to parse response: {}", e.getMessage());
            return new FetchResult.Failure("Failed to parse response: " + e.getMessage(), e);
        }
    }

    private int parseCheckpoint(String checkpoint) {
        if (checkpoint == null || checkpoint.isEmpty()) {
            return 0;
        }
        return Integer.parseInt(checkpoint);
    }

    private long calculateBackoff(int attempt) {
        long baseDelay = (long) Math.pow(2, attempt) * 1000;
        double jitter = 0.5 + ThreadLocalRandom.current().nextDouble();
        return (long) (baseDelay * jitter);
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static class RateLimitException extends RuntimeException {
        private final long retryAfterSeconds;

        public RateLimitException(String message, long retryAfterSeconds) {
            super(message);
            this.retryAfterSeconds = retryAfterSeconds;
        }

        public long getRetryAfterSeconds() {
            return retryAfterSeconds;
        }
    }

    private static class ServerErrorException extends RuntimeException {
        public ServerErrorException(String message) {
            super(message);
        }
    }
}