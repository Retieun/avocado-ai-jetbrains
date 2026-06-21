# Avocado AI

Avocado AI is a small PyCharm plugin that generates `pytest` tests for the Python function under your caret.

The goal is not to build a giant coding agent. I wanted a focused JetBrains demo that is actually usable: put the caret in a function, ask for tests, review the result, and then decide whether to insert it.

## Demo Flow

1. Open a Python file in PyCharm.
2. Put the caret inside a function.
3. Right-click and run **Avocado AI: Generate Tests**.
4. Review the generated `pytest` code in the preview dialog.
5. Click **Insert into Test File** if it looks good.

Avocado AI never writes tests directly. You always get a preview first.

## Architecture

The plugin is split into a few small pieces:

- `GenerateTestsAction` is the IDE entry point. It shows up in the editor menu, checks that the caret is in a Python file, and starts generation in the background.
- `PythonFunctionReader` uses PyCharm PSI to find the function under the caret. It extracts the function name, parameters, return annotation, docstring, containing class, imports, and source body.
- `PromptBuilder` turns that function context into a compact prompt. The prompt is intentionally narrow: current function plus current file imports, not the whole project.
- `OpenAiClient` calls the OpenAI Chat Completions API and returns plain Python test code.
- `GeneratedTestsDialog` shows the generated tests before anything is written.
- `TestFileResolver` and `TestFileInserter` decide where the tests should go and append/create the file after confirmation.

This keeps the risky parts separated. The JetBrains action does IDE work, the PSI reader does code understanding, the prompt builder owns the LLM input, and the inserter owns file changes.

## Why This Shape

For an interview project, I chose a test generator instead of full autocomplete because it gives a real JetBrains workflow without hiding the interesting parts behind a huge amount of editor-state machinery.

The main things I wanted to show:

- I can build and run a real JetBrains plugin from the official template.
- I can use Python PSI instead of scraping random editor text.
- I can keep LLM context small and explain exactly what is sent.
- I can make the write path reviewable instead of auto-changing files.
- I can leave a clean path for swapping OpenAI with another backend later.

## Privacy Boundary

For v1, Avocado AI only sends:

- The Python function under the caret
- Imports from the current file
- Function metadata, like name, parameters, return annotation, docstring, and containing class
- Current file name/path metadata

It does not scan the repository for hidden context, index other files, or read unrelated source files for the prompt.

## Current Scope

- Python only
- `pytest` only
- OpenAI API only
- Preview-before-write only

The model defaults to `gpt-4.1-mini`, but you can change the OpenAI model name in settings.

## Settings

Open **Settings | Tools | Avocado AI** to configure:

- OpenAI API key, stored in JetBrains Password Safe
- Model name
- Request timeout

## What I Would Build Next

The next useful step is a provider abstraction:

- Keep the current OpenAI client.
- Add a `TestGenerationClient` interface.
- Add configurable base URL support for OpenAI-compatible providers like DeepSeek.
- Store provider-specific API keys separately.

After that, I would improve test insertion so it understands more project layouts, then add a small evaluation set of Python functions and expected test qualities.

## Development

This project was scaffolded from `JetBrains/intellij-platform-plugin-template`.

Useful commands:

```powershell
.\gradlew.bat check
.\gradlew.bat runIde
```

This repo uses a local JDK under `.tools/` during development on this machine because Java was not already on PATH. The folder is ignored by git.
