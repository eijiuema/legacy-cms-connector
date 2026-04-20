package com.connectorjournal.connector.fetcher.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.connectorjournal.connector.Document;
import com.connectorjournal.connector.ratelimit.RateLimiter;
import com.connectorjournal.connector.client.ConnectorJournalClient;
import com.connectorjournal.connector.fetcher.Fetcher;

import java.util.HashMap;
import java.util.Map;

public class CommentFetcher extends Fetcher {

    public CommentFetcher(ConnectorJournalClient client, RateLimiter rateLimiter, int maxRetries, int batchSize) {
        super(client, rateLimiter, maxRetries, batchSize);
    }

    @Override
    public String getEndpointPath() {
        return "/comments";
    }

    @Override
    public String getResponseKey() {
        return "comments";
    }

    @Override
    public String getFetcherId() {
        return "comment";
    }

    @Override
    public Document mapToDocument(JsonNode node) {
        Map<String, Object> fields = new HashMap<>();

        long id = node.has("id") ? node.get("id").asLong() : 0;
        String body = node.has("body") ? node.get("body").asText() : "";
        long postId = node.has("postId") ? node.get("postId").asLong() : 0;

        Map<String, Object> user = new HashMap<>();
        if (node.has("user") && node.get("user").isObject()) {
            JsonNode userNode = node.get("user");
            user.put("id", userNode.has("id") ? userNode.get("id").asLong() : 0);
            user.put("username", userNode.has("username") ? userNode.get("username").asText() : "");
            user.put("fullName", userNode.has("fullName") ? userNode.get("fullName").asText() : "");
        }

        fields.put("id", id);
        fields.put("body", body);
        fields.put("postId", postId);
        fields.put("user", user);

        return new Document(String.valueOf(id), "comment", fields);
    }
}