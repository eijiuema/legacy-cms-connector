package com.connectorjournal.connector.checkpoint;

import com.connectorjournal.connector.Document;

import java.util.List;

public interface CommitHandler {
    void commitCheckpoint(String fetcherId, List<Document> documents, String checkpoint);

    String loadCheckpoint(String fetcherId);
}