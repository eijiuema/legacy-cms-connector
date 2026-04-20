Prompt
---
Right now the only functionality in CommitHandler is writing commits, not consuming after a restart. We need the
Orchestrator to resume processing from where it last stopped for each entity type.

If a checkpoint for a given fetcher does not exist, return null.

Use a JSON file containing all checkpoints per fetcher id, like so:

```json
{
  "post": "100",
  "comment": "200",
  "user": "50"
}
```

Why
---
During review, I noticed the current implementation didn't have a way to resume processing from the last checkpoint
after a restart. The plan itself didn't mention it explicitly, so I pointed the model to CommitHandler noting how it was
only used for writing commits and tasked it for a way in which Orchestrator could resume processing per entity type.

Expectation vs Result
---
The model did exactly what was asked, it:

- updated CommitHandler to differentiate between fetchers and added a writeCheckpoint method;
- updated Orchestrator to read the last checkpoint for each fetcher before starting to fetch;
- updated FileSystemCommitHandler to write checkpoints in a JSON file containing all checkpoints per fetcher id.

Model
---
MiniMax M2.5 Free (through OpenCode CLI)