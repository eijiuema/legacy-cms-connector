Implement a connector that fetches data from an API endpoint that may have transient failures, is rate limited and
paginates it's records.

# Components

## ConnectorConfig

baseUrl, rateLimit, checkpointPath, maxRetries and batchSize are provided as configuration parameters in a
ConnectorConfig class.

## Fetcher

Retries, rate limiting, pagination and retrying must be handled by an abstract Fetcher that will be extended by each
type
of entity (e.g. PostFetcher, CommentFetcher, UserFetcher, etc).

If we receive any 429 Too Many Requests response, we should wait for the time specified in the Retry-After header before
retrying the request.

If we receive any 5xx response, we should retry the request with an exponential backoff + jitter strategy, starting with a 1
second delay and doubling the delay for each subsequent retry, up to a maximum of 5 retries.

fetch method will receive a checkpoint and return a list of Documents and a new checkpoint string that represents the
last successfully fetched record. If the fetch fails, it should return a FetchResult.Failure.

FetchResult is a sealed interface that has two implementations: Success and Failure. Success contains the list of
Documents and the new checkpoint, while Failure contains an error message and the exception that caused the failure.

An empty list of Documents and a null checkpoint indicates that there are no more records to fetch.

Child classes will implement:

- String getEndpointPath() - used by abstract fetcher to know which endpoint to call
- String getResponseKey() - used by abstract fetcher to know which key in the response contains the list of records
- Document mapToDocument(JsonNode node) - used by abstract fetcher to map each record in the response to a Document

## PostFetcher

Endpoint path: /posts
Response key: posts

Fields to map:

- id: Long
- title: String
- body: String
- tags: List<String>
- userId: Long

## CommentFetcher

Endpoint path: /comments
Response key: comments
Fields to map:

- id: Long
- body: String
- postId: Long
- user:
    - id: Long
    - username: String
    - fullName: String

## UserFetcher

Endpoint path: /users
Response key: users
Fields to map:

- id: Long
- username: String
- firstName: String
- lastName: String
- role: String

## ConnectorOrchestrator

The ConnectorOrchestrator will be responsible for orchestrating fetchers and commiting checkpoints.

It takes a list of Fetchers as input and will call the fetch() method of each fetcher
until it returns null, then go to the next fetcher.

After each successful fetch call, it will call CommitHandler.commitCheckpoint(List<Document> documents, String
checkpoint) to commit the checkpoint. If a fetch call fails, log an error, mark the current fetcher as failed and skip
to the next fetcher.

After all fetchers have been processed, log a summary of the results (number of records fetched, number of failures,
etc).

## Document

Document is our DTO that represents a record fetched from the API.

It should contain the following fields:

- id: String (unique identifier of the record, used for checkpointing)
- type: String (type of the record, e.g. "post", "comment", "user")
- fields: Map<String, Object> (fields of the record)

## CommitHandler

CommitHandler is an interface for committing checkpoints after each successful fetch.
It has a method commitCheckpoint(List<Document> documents, String checkpoint) that takes the list of fetched documents
and the new checkpoint string, and commits the checkpoint to a persistent storage.

## FileSystemCommitHandler

FileSystemCommitHandler is an implementation of CommitHandler that writes the checkpoint to a file on the local
filesystem. The file path can be specified in the ConnectorConfig.

## ConnectorJournalClient

Handles HTTP calls to the API endpoint. It should have a method HttpResponse<String> fetch(String path, int skip, int
limit).

# Testing

Use JUnit 5 + Mockito for testing.

Mock ConnectorJournalClient.

Unit test all Fetcher's map____ToDocument methods.

Unit test Fetcher's retry logic.

Unit test Fetcher's checkpoint behavior.

Integration test ConnectorOrchestrator with multiple fetchers, mocking the ConnectorJournalClient to return paginated
responses, and verifying that checkpoints are committed correctly and that the orchestrator handles failures as
expected.

# Languages, Libraries and Tools

Use JDK 21, Gradle and no frameworks.
Use JUnit 5 and Mockito for testing.
Use Jackson for JSON parsing.
Use SLF4J for logging.