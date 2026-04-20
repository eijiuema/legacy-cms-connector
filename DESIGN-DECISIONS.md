# Design Decisions

## Abstract Fetcher

Having an abstract `Fetcher` base class with concrete methods for common logic (HTTP calls, retries, rate
limiting) allows more code reuse and a clean separation of concerns. Each fetcher only needs to implement the
specifics of its endpoint and response parsing, while the base class handles all the shared mechanics.

If any future fetchers have unique requirements (e.g. different pagination strategy), we can override the relevant
methods in the base class without affecting others.

---

## Sequential Fetching

The orchestrator runs fetchers sequentially (Posts, then Comments, then Users) rather than in parallel. This simplifies
checkpoint management and avoids potential rate limit conflicts (as we are sharing rate limits between all 3 endpoints).

---

## Checkpointing Strategy

A checkpoint to the last retrieved item for each endpoint gives us resumability without much complexity. If the fetcher
fails or there is new data to be fetched, we can simply start from the last checkpoint.

---

## CommitHandler interface + FileSystemCommitHandler implementation

The `CommitHandler` interface abstracts away the persistence mechanism for checkpoints and documents. The provided
`FileSystemCommitHandler` is a simple implementation that writes checkpoints to the filesystem. This allows flexibility
to swap out the persistence layer in the future (e.g. database, cloud storage) without changing the fetcher logic.

---

## Document Schema - Field Selection

### Post

- **Included**: id, title, body, tags (array), userId
- **Excluded**: reactions, views

**Rationale**: Tags provide useful categorization; userId enables joining with users. Reactions/views are volatile
metadata that may not be needed for indexing.

### Comment

- **Included**: id, body, postId, user (nested object with id, username, fullName)
- **Excluded**: likes

**Rationale**: Nested user object preserved because commenter identity is valuable for indexing. PostId enables linking
back to posts. Likes are volatile metadata that may not be needed for indexing.

### User

- **Included**: id, username, firstName, lastName, role
- **Excluded**: everything else

**Rationale**: Basic identity fields (name, username, role) are essential for user lookup. Excluded fields are
personal/private data not needed for typical indexing use cases. There is a case for including fields like country,
university or title, but in the context of a local newspaper index, these may be less relevant and could be added later
if needed.

---

## Retry Strategy

Retry some errors while allowing others to surface immediately, but never skip
records. This ensures we don't silently lose data or mask issues.

- **5xx errors**: Retry with exponential backoff, as these are likely transient server issues.
- **429 Too Many Requests**: Respect the `Retry-After` header if present, otherwise use a default backoff time. This
  ensures we comply with rate limits.
- **4xx errors (other than 429)**: Do not retry, as these indicate client-side issues that won't be resolved by
  retrying (e.g. bad request, unauthorized).
- Parsing exceptions: Do not retry, as these indicate issues with the response format or our parsing logic that won't be
  resolved by retrying.
- Other exceptions: Crash, the connector has checkpoints and will resume from the last checkpoint on the next
  run. This allows us to surface unexpected issues without silently swallowing them. In the future we could consider
  catching specific transient exceptions (e.g. network timeouts) and retrying those.

---

## Test coverage

The tests cover fetchers and commit handler through unit tests and orchestrator through an integration test. This
ensures that individual components work correctly in isolation, and that the overall workflow functions as expected.

Features like RateLimiting and BackoffStrategy weren't covered in unit tests since they are integrated into the fetcher
logic and would require more complex mocking of time and HTTP responses. Also, in real scenarios we would likely use
libraries like Bucket4j or Resilience4j.

---

## What could be added with more time

- Better exception handling (e.g. retry on network issues instead of crashing)
- Enrich Post documents with User information
- Field selection/mapping through configuration instead of implementation
