package com.connectorjournal.connector.fetcher.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.connectorjournal.connector.Document;
import com.connectorjournal.connector.client.ConnectorJournalClient;
import com.connectorjournal.connector.ratelimit.RateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserFetcherTest {
    private UserFetcher fetcher;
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
        fetcher = new UserFetcher(client, noOpLimiter, 5, 100);
        objectMapper = new ObjectMapper();
    }

    @Test
    void mapToDocument_shouldMapAllFields() throws Exception {
        String json = """
            {
                "id": 1,
                "username": "johndoe",
                "firstName": "John",
                "lastName": "Doe",
                "role": "admin"
            }
            """;

        JsonNode node = objectMapper.readTree(json);
        Document doc = fetcher.mapToDocument(node);

        assertEquals("1", doc.id());
        assertEquals("user", doc.type());
        assertEquals(1L, doc.fields().get("id"));
        assertEquals("johndoe", doc.fields().get("username"));
        assertEquals("John", doc.fields().get("firstName"));
        assertEquals("Doe", doc.fields().get("lastName"));
        assertEquals("admin", doc.fields().get("role"));
    }

    @Test
    void mapToDocument_shouldHandleMissingFields() throws Exception {
        String json = """
            {
                "id": 2
            }
            """;

        JsonNode node = objectMapper.readTree(json);
        Document doc = fetcher.mapToDocument(node);

        assertEquals("2", doc.id());
        assertEquals("", doc.fields().get("username"));
    }

    @Test
    void getEndpointPath_shouldReturnUsers() {
        assertEquals("/users", fetcher.getEndpointPath());
    }

    @Test
    void getResponseKey_shouldReturnUsers() {
        assertEquals("users", fetcher.getResponseKey());
    }
}