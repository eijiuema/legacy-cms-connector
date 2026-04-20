Prompt
---
Implement @PLAN.md

Why
---
I used a [PLAN.md](0_PLAN.md) file to bootstrap the project structure in a single prompt.
The goal was to generate all the necessary files so I could focus more on behavior rather than writing code.

The plan itself was designed after reading through the requirements and deciding about code structure like class
responsibilities, error handling, checkpoint mechanism, etc.

Expectation vs Result
---
The model did a great job at generating the files and initial code. The generated code was mostly complete and
compilable.

I did do some minor adjustments to the generated code:

- added slf4j-simple dependency for logging;
- updated dependencies versions;
- organized classes into packages for better clarity;
- removed unnecessary throws declarations in test methods;
- replaced POJOs with records;
- isolated ConnectorOrchestrator tests from FileSystemCommitHandler tests (for some reason they were created in the
  same file).

Model
---
MiniMax M2.5 Free (through OpenCode CLI)