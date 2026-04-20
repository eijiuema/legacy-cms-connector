# connector-journal-connector

A Java-based data connector with checkpoint-based resumability for fetching data from DummyJSON endpoints.

## Features

- **Multiple fetchers**: Posts, Comments, and Users
- **Rate limiting**: Token bucket algorithm for API request throttling
- **Retry logic**: Configurable retry attempts with exponential backoff
- **Checkpoint/resume**: Persist fetch state to resume from last position after interruption
- **Extensible**: Easy to add new fetchers for different data types

## Prerequisites

- Java 21
- Gradle (wrapper included)

## Build

```bash
./gradlew build
```

## Configuration

Create a `config.properties` file with the following properties:

| Property         | Description                         | Required |
|------------------|-------------------------------------|----------|
| `baseUrl`        | Base URL of the REST API            | Yes      |
| `rateLimit`      | Maximum requests per minute         | Yes      |
| `checkpointPath` | Directory for checkpoint file       | Yes      |
| `maxRetries`     | Maximum retry attempts (default: 5) | No       |
| `batchSize`      | Limit for requests (default: 100)   | No       |

Example:

```properties
baseUrl=https://dummyjson.com
rateLimit=100
checkpointPath=./checkpoint.json
maxRetries=5
batchSize=30
```

## Run

```bash
./gradlew run --args="config.properties"
```

## Test

```bash
./gradlew test
```

## Troubleshooting

### Reset checkpoints

To start fetching from the start, edit or delete the checkpoint file (default: `app/checkpoint.json`).