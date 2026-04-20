package com.connectorjournal.connector.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class ConnectorJournalClient {
    private static final Logger logger = LoggerFactory.getLogger(ConnectorJournalClient.class);

    private final String baseUrl;
    private final HttpClient httpClient;

    public ConnectorJournalClient(String baseUrl) {
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newHttpClient();
    }

    public com.connectorjournal.connector.client.HttpResponse<String> fetch(String path, int skip, int limit) {
        String url = baseUrl + path + "?skip=" + skip + "&limit=" + limit;
        logger.debug("Fetching from {}", url);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            String retryAfter = response.headers().firstValue("Retry-After").orElse(null);

            return new com.connectorjournal.connector.client.HttpResponse<>(response.statusCode(), response.body(), retryAfter);
        } catch (Exception e) {
            logger.error("Failed to fetch from {}: {}", url, e.getMessage());
            throw new RuntimeException("Failed to fetch from " + url, e);
        }
    }
}