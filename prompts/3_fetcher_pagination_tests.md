Prompt
---
Create pagination unit tests for @app\src\main\java\com\connectorjournal\connector\fetcher\Fetcher.java, cover the following scenarios:
1. Advance checkpoint after successful fetch
2. Return null checkpoint when results are empty
3. Fallback to 0 when checkpoint is null
4. Run a full pagination sequence

Why
---
The Fetcher's pagination functionality wasn't covered by the initial prompt tests.

Expectation vs Result
---
Went exactly as expected, no adjustments were necessary.

Model
---
MiniMax M2.5 Free (through OpenCode CLI)