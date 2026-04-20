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

class FetcherPaginationTest {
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
    void checkpoint_shouldAdvanceAfterSuccessfulFetch() {
        when(mockClient.fetch("/test", 0, 100))
            .thenReturn(new HttpResponse<>(200, "{\"data\":[{\"id\":1},{\"id\":2},{\"id\":3}]}", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);
        FetchResult result = fetcher.fetch("0");

        assertInstanceOf(FetchResult.Success.class, result);
        FetchResult.Success success = (FetchResult.Success) result;
        assertEquals(3, success.documents().size());
        assertEquals("3", success.checkpoint());
    }

    @Test
    void checkpoint_shouldReturnNullWhenResultsEmpty() {
        when(mockClient.fetch("/test", 0, 100))
            .thenReturn(new HttpResponse<>(200, "{\"data\":[]}", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);
        FetchResult result = fetcher.fetch(null);

        assertInstanceOf(FetchResult.Success.class, result);
        FetchResult.Success success = (FetchResult.Success) result;
        assertTrue(success.documents().isEmpty());
        assertNull(success.checkpoint());
    }

    @Test
    void checkpoint_shouldFallbackOnNullValue() {
        when(mockClient.fetch("/test", 0, 100))
            .thenReturn(new HttpResponse<>(200, "{\"data\":[]}", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);
        FetchResult result = fetcher.fetch(null);

        assertInstanceOf(FetchResult.Success.class, result);
        verify(mockClient).fetch("/test", 0, 100);
    }

    @Test
    void checkpoint_shouldFailOnInvalidValue() {
        when(mockClient.fetch("/test", 0, 100))
                .thenReturn(new HttpResponse<>(200, "{\"data\":[]}", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);
        FetchResult result = fetcher.fetch("a");

        assertInstanceOf(FetchResult.Failure.class, result);
        verifyNoInteractions(mockClient);
    }

    @Test
    void checkpoint_shouldHandleFullPaginationSequence() {
        when(mockClient.fetch("/test", 0, 100))
            .thenReturn(new HttpResponse<>(200, "{\"data\":[{\"id\":1},{\"id\":2}]}", null));
        when(mockClient.fetch("/test", 2, 100))
            .thenReturn(new HttpResponse<>(200, "{\"data\":[{\"id\":3},{\"id\":4}]}", null));
        when(mockClient.fetch("/test", 4, 100))
            .thenReturn(new HttpResponse<>(200, "{\"data\":[]}", null));

        TestFetcher fetcher = new TestFetcher(mockClient, noOpLimiter);

        FetchResult page1 = fetcher.fetch(null);
        assertInstanceOf(FetchResult.Success.class, page1);
        assertEquals("2", ((FetchResult.Success) page1).checkpoint());

        FetchResult page2 = fetcher.fetch(((FetchResult.Success) page1).checkpoint());
        assertInstanceOf(FetchResult.Success.class, page2);
        assertEquals("4", ((FetchResult.Success) page2).checkpoint());

        FetchResult page3 = fetcher.fetch(((FetchResult.Success) page2).checkpoint());
        assertInstanceOf(FetchResult.Success.class, page3);
        assertNull(((FetchResult.Success) page3).checkpoint());
    }

}