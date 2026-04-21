# Multi-Tool Agent Loop — Java Spring Boot

A Java Spring Boot implementation of an agentic loop using the Anthropic Claude API.
Built as part of the **Claude Certified Architect — Foundations** exam preparation.

---

## What This Project Demonstrates

This project implements the core agentic architecture pattern tested in **Domain 1 (27%)** of the Claude Certified Architect exam:

- Model-driven tool selection — Claude decides which tool to call based on context
- Agentic loop lifecycle — driven by `stop_reason`, not arbitrary iteration caps
- Multi-tool setup — calculator and web search registered with proper JSON Schema
- Conversation history management — tool results appended correctly across turns
- Safety iteration cap — fallback bound, never the primary stopping mechanism

---

## Project Structure

```
src/main/java/org/example/
├── Model/
│   ├── Tool.java              # Tool POJO with name, description, input_schema
│   └── Message.java           # Message POJO with role and content
├── Service/
│   ├── ClaudeApiService.java  # Claude API client, tool definitions, HTTP calls
│   └── ToolExecutorService.java # Tool execution logic (calculator + web search)
├── AgentRunner.java           # Main agentic loop, CommandLineRunner
└── resources/
    └── application.properties # API key configuration
```

---

## How The Agentic Loop Works

```
User Input
    ↓
Send to Claude API with tools registered
    ↓
Check stop_reason
    ├── "tool_use"  → Execute tool → Append result → Loop again
    └── "end_turn"  → Extract final text → Return to user
```

The loop is **stop_reason driven** — this is the correct pattern.
Using content-type checks or natural language parsing to terminate the loop is an anti-pattern.

---

## Tools Registered

### Calculator Tool
```json
{
  "name": "calculator",
  "description": "Solve the math expression",
  "input_schema": {
    "type": "object",
    "properties": {
      "expression": {
        "type": "string",
        "description": "Math expression to evaluate e.g. 2+2"
      }
    },
    "required": ["expression"]
  }
}
```

### Web Search Tool (Stub)
```json
{
  "name": "web_search",
  "description": "Search the query on the web",
  "input_schema": {
    "type": "object",
    "properties": {
      "query": {
        "type": "string",
        "description": "The search query to look up"
      }
    },
    "required": ["query"]
  }
}
```

---

## Tool Result Message Format

When Claude requests a tool, the result must be appended in this exact format:

```java
// 1. Append assistant message with tool use block
messages.add(new Message("assistant", contentList));

// 2. Append tool result as user message
Map<String, Object> toolResultBlock = new HashMap<>();
toolResultBlock.put("type", "tool_result");
toolResultBlock.put("tool_use_id", contentBlock.get("id")); // must match
toolResultBlock.put("content", toolResult);
messages.add(new Message("user", List.of(toolResultBlock)));
```

The `tool_use_id` is critical — Claude uses it to match the result to the original tool request.

---

## Safety Iteration Cap

```java
private static final int MAX_ITERATIONS = 20;
int iterationCount = 0;

while (true) {
    if (iterationCount >= MAX_ITERATIONS) {
        System.out.println("WARNING: Max iterations reached — possible infinite loop!");
        break;
    }
    iterationCount++;
    // loop logic...
}
```

> The cap is a **safety fallback only** — normal queries terminate via `stop_reason`
> well before reaching 20 iterations. Using the cap as the primary stopping
> mechanism is an anti-pattern tested on the exam.

---

## Setup

### Prerequisites
- Java 17+
- Maven
- Anthropic API key (`sk-ant-...`) from [console.anthropic.com](https://console.anthropic.com)

### Configuration

Add your API key to `src/main/resources/application.properties`:
```properties
claude.api.key=sk-ant-your-key-here
```

> ⚠️ Never commit your API key to version control.
> Add `application.properties` to `.gitignore`.

### Run
```bash
mvn spring-boot:run
```

---

## Expected Output

For prompt `"solve 7*6"`:
```
Claude requests tool: calculator with expression: 7*6
Tool result: 42.0
Final Answer: 7 multiplied by 6 equals 42.
```

For sequential tool calls `"Search speed of light then calculate time to reach moon"`:
```
Claude requests tool: web_search with query: speed of light
Tool result: Mock search results for: speed of light...
Claude requests tool: calculator with expression: 384400/299792
Tool result: 1.282...
Final Answer: Light takes approximately 1.28 seconds to reach the moon.
```

---

## Key Exam Concepts Demonstrated

| Concept | Implementation |
|---|---|
| Agentic loop | `while(true)` driven by `stop_reason` |
| Tool selection | Claude decides — model-driven, not hardcoded |
| Tool result format | `tool_result` with `tool_use_id` |
| Conversation history | Full history passed on every API call |
| Safety cap | `MAX_ITERATIONS = 20` as fallback only |
| Encapsulation | Schema builders are `private` methods |
| Spring lifecycle | `@PostConstruct` for safe field initialization |

---

## Related Exam Domain

**Domain 1: Agentic Architecture & Orchestration — 27% of exam**

Task Statements covered:
- 1.1 Design and implement agentic loops for autonomous task execution
- 1.6 Design task decomposition strategies for complex workflows

---

## Tech Stack

- Java 17
- Spring Boot 3.2.4
- RestTemplate (synchronous HTTP)
- Anthropic Claude API (`claude-sonnet-4-20250514`)
- Jackson (JSON serialization)