package com.connectorjournal.connector.fetcher;

import com.connectorjournal.connector.Document;

import java.util.List;

public sealed interface FetchResult {
    record Success(List<Document> documents, String checkpoint) implements FetchResult {
    }

    record Failure(String errorMessage, Exception exception) implements FetchResult {
    }
}