package com.connectorjournal.connector.fetcher;

import com.fasterxml.jackson.databind.JsonNode;
import com.connectorjournal.connector.Document;
import com.connectorjournal.connector.client.ConnectorJournalClient;
import com.connectorjournal.connector.client.HttpResponse;
import com.connectorjournal.connector.ratelimit.RateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FetcherRetryTest {
    private ConnectorJournalClient mockClient;
    private RateLimiter noOpLimiter;

    @BeforeEach
    void setUp() {
        mockClient = Mockito.mock(ConnectorJournalClient.class);
        noOpLimiter = new RateLimiter() {
            @Override
            public void acquire() {}

            @Override
            public void shutdown() {}
        };
    }

    private static class TestFetcher extends Fetcher {
        public TestFetcher(ConnectorJournalClient client, RateLimiter rateLimiter) {
            super(client, rateLimiter, 5, 100);
        }

        @Override
        public String getEndpointPath() {
            return "/test";
        }

        @Override
        public String getResponseKey() {
            return "data";
        }

        @Override
        public String getFetcherId() {
            return "test";
        }

        @Override
        public Document mapToDocument(JsonNode node) {
            return new Document("1", "test", java.util.Map.of());
        }
    }

    @Test
    void fetch_shouldReturnSuccessOn200() {
        when(mockClient.fetch("/test", 0, 100))
            .thenReturn(new HttpResponse<>(200, "{\"data\":[]}", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);
        FetchResult result = fetcher.fetch(null);

        assertInstanceOf(FetchResult.Success.class, result);
        assertTrue(((FetchResult.Success) result).documents().isEmpty());
    }

    @Test
    void fetch_shouldRetryOn429AndReturnSuccess() {
        when(mockClient.fetch("/test", 0, 100))
            .thenReturn(new HttpResponse<>(429, "", "5"))
            .thenReturn(new HttpResponse<>(200, "{\"data\":[]}", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);
        FetchResult result = fetcher.fetch(null);

        assertInstanceOf(FetchResult.Success.class, result);
        verify(mockClient, times(2)).fetch(anyString(), anyInt(), anyInt());
    }

    @Test
    void fetch_shouldRetryOn5xxAndReturnSuccess() {
        when(mockClient.fetch("/test", 0, 100))
            .thenReturn(new HttpResponse<>(500, "", null))
            .thenReturn(new HttpResponse<>(200, "{\"data\":[]}", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);
        FetchResult result = fetcher.fetch(null);

        assertInstanceOf(FetchResult.Success.class, result);
        verify(mockClient, times(2)).fetch(anyString(), anyInt(), anyInt());
    }

    @Test
    void fetch_shouldReturnFailureAfterMaxRetries() {
        when(mockClient.fetch("/test", 0, 100))
            .thenReturn(new HttpResponse<>(500, "", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);
        FetchResult result = fetcher.fetch(null);

        assertInstanceOf(FetchResult.Failure.class, result);
        verify(mockClient, times(6)).fetch(anyString(), anyInt(), anyInt());
    }

    @Test
    void fetch_shouldParseCheckpoint() {
        when(mockClient.fetch("/test", 50, 100))
            .thenReturn(new HttpResponse<>(200, "{\"data\":[]}", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);
        FetchResult result = fetcher.fetch("50");

        assertInstanceOf(FetchResult.Success.class, result);
        verify(mockClient).fetch("/test", 50, 100);
    }

    @Test
    void fetch_shouldReturnFailureOnNon200() {
        when(mockClient.fetch("/test", 0, 100))
            .thenReturn(new HttpResponse<>(404, "", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);
        FetchResult result = fetcher.fetch(null);

        assertInstanceOf(FetchResult.Failure.class, result);
        assertTrue(((FetchResult.Failure) result).errorMessage().contains("404"));
    }
}