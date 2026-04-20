package com.connectorjournal.connector.fetcher.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.connectorjournal.connector.Document;
import com.connectorjournal.connector.ratelimit.RateLimiter;
import com.connectorjournal.connector.client.ConnectorJournalClient;
import com.connectorjournal.connector.fetcher.Fetcher;

import java.util.HashMap;
import java.util.Map;

public class UserFetcher extends Fetcher {

    public UserFetcher(ConnectorJournalClient client, RateLimiter rateLimiter, int maxRetries, int batchSize) {
        super(client, rateLimiter, maxRetries, batchSize);
    }

    @Override
    public String getEndpointPath() {
        return "/users";
    }

    @Override
    public String getResponseKey() {
        return "users";
    }

    @Override
    public String getFetcherId() {
        return "user";
    }

    @Override
    public Document mapToDocument(JsonNode node) {
        Map<String, Object> fields = new HashMap<>();

        long id = node.has("id") ? node.get("id").asLong() : 0;
        String username = node.has("username") ? node.get("username").asText() : "";
        String firstName = node.has("firstName") ? node.get("firstName").asText() : "";
        String lastName = node.has("lastName") ? node.get("lastName").asText() : "";
        String role = node.has("role") ? node.get("role").asText() : "";

        fields.put("id", id);
        fields.put("username", username);
        fields.put("firstName", firstName);
        fields.put("lastName", lastName);
        fields.put("role", role);

        return new Document(String.valueOf(id), "user", fields);
    }
}