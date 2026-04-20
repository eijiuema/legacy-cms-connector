package com.connectorjournal.connector.fetcher.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.connectorjournal.connector.Document;
import com.connectorjournal.connector.client.ConnectorJournalClient;
import com.connectorjournal.connector.ratelimit.RateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PostFetcherTest {
    private PostFetcher fetcher;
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
        fetcher = new PostFetcher(client, noOpLimiter, 5, 100);
        objectMapper = new ObjectMapper();
    }

    @Test
    void mapToDocument_shouldMapAllFields() throws Exception {
        String json = """
            {
                "id": 1,
                "title": "Test Post",
                "body": "This is the post body",
                "tags": ["java", "test"],
                "userId": 100
            }
            """;

        JsonNode node = objectMapper.readTree(json);
        Document doc = fetcher.mapToDocument(node);

        assertEquals("1", doc.id());
        assertEquals("post", doc.type());
        assertEquals(1L, doc.fields().get("id"));
        assertEquals("Test Post", doc.fields().get("title"));
        assertEquals("This is the post body", doc.fields().get("body"));
        assertEquals(100L, doc.fields().get("userId"));
        assertInstanceOf(java.util.List.class, doc.fields().get("tags"));
    }

    @Test
    void mapToDocument_shouldHandleEmptyTags() throws Exception {
        String json = """
            {
                "id": 2,
                "title": "Test",
                "body": "Body",
                "tags": [],
                "userId": 1
            }
            """;

        JsonNode node = objectMapper.readTree(json);
        Document doc = fetcher.mapToDocument(node);

        assertEquals("2", doc.id());
        assertTrue(((java.util.List<?>) doc.fields().get("tags")).isEmpty());
    }

    @Test
    void mapToDocument_shouldHandleMissingFields() throws Exception {
        String json = """
            {
                "id": 3
            }
            """;

        JsonNode node = objectMapper.readTree(json);
        Document doc = fetcher.mapToDocument(node);

        assertEquals("3", doc.id());
        assertNotNull(doc.fields().get("id"));
        assertEquals("", doc.fields().get("title"));
    }

    @Test
    void getEndpointPath_shouldReturnPosts() {
        assertEquals("/posts", fetcher.getEndpointPath());
    }

    @Test
    void getResponseKey_shouldReturnPosts() {
        assertEquals("posts", fetcher.getResponseKey());
    }
}