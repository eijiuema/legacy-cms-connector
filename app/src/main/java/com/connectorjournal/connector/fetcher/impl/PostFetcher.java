package com.connectorjournal.connector.fetcher.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.connectorjournal.connector.Document;
import com.connectorjournal.connector.ratelimit.RateLimiter;
import com.connectorjournal.connector.client.ConnectorJournalClient;
import com.connectorjournal.connector.fetcher.Fetcher;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PostFetcher extends Fetcher {

    public PostFetcher(ConnectorJournalClient client, RateLimiter rateLimiter, int maxRetries, int batchSize) {
        super(client, rateLimiter, maxRetries, batchSize);
    }

    @Override
    public String getEndpointPath() {
        return "/posts";
    }

    @Override
    public String getResponseKey() {
        return "posts";
    }

    @Override
    public String getFetcherId() {
        return "post";
    }

    @Override
    public Document mapToDocument(JsonNode node) {
        Map<String, Object> fields = new HashMap<>();

        long id = node.has("id") ? node.get("id").asLong() : 0;
        String title = node.has("title") ? node.get("title").asText() : "";
        String body = node.has("body") ? node.get("body").asText() : "";
        long userId = node.has("userId") ? node.get("userId").asLong() : 0;

        List<String> tags = new ArrayList<>();
        if (node.has("tags") && node.get("tags").isArray()) {
            ArrayNode tagsNode = (ArrayNode) node.get("tags");
            for (JsonNode tag : tagsNode) {
                tags.add(tag.asText());
            }
        }

        fields.put("id", id);
        fields.put("title", title);
        fields.put("body", body);
        fields.put("tags", tags);
        fields.put("userId", userId);

        return new Document(String.valueOf(id), "post", fields);
    }
}