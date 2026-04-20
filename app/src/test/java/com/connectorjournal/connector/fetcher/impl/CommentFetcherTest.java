package com.connectorjournal.connector.fetcher.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.connectorjournal.connector.Document;
import com.connectorjournal.connector.client.ConnectorJournalClient;
import com.connectorjournal.connector.ratelimit.RateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommentFetcherTest {
    private CommentFetcher fetcher;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        ConnectorJournalClient client = new ConnectorJournalClient("http://localhost:8080");
        RateLimiter noOpLimiter = new RateLimiter() {
            @Override
            public void acquire() {
            }

            @Override
            public void shutdown() {
            }
        };
        fetcher = new CommentFetcher(client, noOpLimiter, 5, 100);
        objectMapper = new ObjectMapper();
    }

    @Test
    void mapToDocument_shouldMapAllFields() throws Exception {
        String json = """
            {
                "id": 1,
                "body": "Great post!",
                "postId": 100,
                "user": {
                    "id": 50,
                    "username": "johndoe",
                    "fullName": "John Doe"
                }
            }
            """;

        JsonNode node = objectMapper.readTree(json);
        Document doc = fetcher.mapToDocument(node);

        assertEquals("1", doc.id());
        assertEquals("comment", doc.type());
        assertEquals(1L, doc.fields().get("id"));
        assertEquals("Great post!", doc.fields().get("body"));
        assertEquals(100L, doc.fields().get("postId"));
        assertInstanceOf(java.util.Map.class, doc.fields().get("user"));

        java.util.Map<?, ?> user = (java.util.Map<?, ?>) doc.fields().get("user");
        assertEquals(50L, user.get("id"));
        assertEquals("johndoe", user.get("username"));
        assertEquals("John Doe", user.get("fullName"));
    }

    @Test
    void mapToDocument_shouldHandleMissingUser() throws Exception {
        String json = """
            {
                "id": 2,
                "body": "Comment",
                "postId": 1
            }
            """;

        JsonNode node = objectMapper.readTree(json);
        Document doc = fetcher.mapToDocument(node);

        assertEquals("2", doc.id());
        java.util.Map<?, ?> user = (java.util.Map<?, ?>) doc.fields().get("user");
        assertNotNull(user);
    }

    @Test
    void getEndpointPath_shouldReturnComments() {
        assertEquals("/comments", fetcher.getEndpointPath());
    }

    @Test
    void getResponseKey_shouldReturnComments() {
        assertEquals("comments", fetcher.getResponseKey());
    }
}