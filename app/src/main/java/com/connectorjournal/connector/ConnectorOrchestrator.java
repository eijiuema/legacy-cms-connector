package com.connectorjournal.connector;

import com.connectorjournal.connector.checkpoint.CommitHandler;
import com.connectorjournal.connector.fetcher.FetchResult;
import com.connectorjournal.connector.fetcher.Fetcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class ConnectorOrchestrator {
    private static final Logger logger = LoggerFactory.getLogger(ConnectorOrchestrator.class);

    private final List<Fetcher> fetchers;
    private final CommitHandler commitHandler;

    public ConnectorOrchestrator(List<Fetcher> fetchers, CommitHandler commitHandler) {
        this.fetchers = fetchers;
        this.commitHandler = commitHandler;
    }

    public void run() {
        logger.info("Starting connector orchestrator");

        logger.info("Created {} fetchers", fetchers.size());

        int totalRecords = 0;
        int totalFailures = 0;

        for (Fetcher fetcher : fetchers) {
            logger.info("Processing fetcher: {}", fetcher.getClass().getSimpleName());

            String checkpoint = commitHandler.loadCheckpoint(fetcher.getFetcherId());
            logger.info("Loaded checkpoint for {}: {}", fetcher.getFetcherId(), checkpoint);

            int fetcherRecords = 0;
            int fetcherFailures = 0;

            boolean shouldContinue = true;
            while (shouldContinue) {
                FetchResult result = fetcher.fetch(checkpoint);

                switch (result) {
                    case FetchResult.Success(List<Document> documents, String newCheckpoint) -> {
                        if (documents.isEmpty()) {
                            logger.info("No more records to fetch from {}", fetcher.getClass().getSimpleName());
                            shouldContinue = false;
                        } else {
                            commitHandler.commitCheckpoint(fetcher.getFetcherId(), documents, newCheckpoint);
                            fetcherRecords += documents.size();
                            checkpoint = newCheckpoint;
                        }
                    }
                    case FetchResult.Failure(String errorMessage, Exception exception) -> {
                        logger.error("Fetch failed for {}: {}", fetcher.getClass().getSimpleName(), errorMessage, exception);
                        fetcherFailures++;
                        totalFailures++;
                        shouldContinue = false;
                    }
                }
            }

            totalRecords += fetcherRecords;
            logger.info("Fetcher {} completed: {} records, {} failures", fetcher.getClass().getSimpleName(), fetcherRecords, fetcherFailures);
        }

        logger.info("Connector orchestrator completed: {} total records, {} total failures", totalRecords, totalFailures);
    }
}