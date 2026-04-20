package com.connectorjournal.connector.config;

public record ConnectorConfig(
    String baseUrl,
    int rateLimit,
    String checkpointPath,
    int maxRetries,
    int batchSize
) {
}