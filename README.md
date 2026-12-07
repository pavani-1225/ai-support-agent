# AI Customer Support Agent (Java + Spring Boot)

An AI agent for a fictional online store. A customer chats in plain language, and the agent looks up orders,
checks refund eligibility, issues refunds within a limit, answers policy questions from documents with
citations, and hands over to a human when it cannot help.

Built by S Pavani, a final-year electronics engineering student, as a project in backend and AI engineering.

## What it does

| Capability | How it works |
|---|---|
| Order lookup | A tool that reads orders from PostgreSQL |
| Refunds | Eligibility rules in Java. Refunds up to Rs. 5,000 are automatic; larger ones wait in a human approval queue |
| Customer verification | The name given must match the name on the order before any tool returns data |
| Policy questions (RAG) | Policy documents are split into chunks, embedded and searched; answers cite the source file |
| "I don't know" | The agent says so and offers a support ticket instead of guessing |
| Memory | Per-session chat memory (last 20 messages) |
| Evaluation | 56 automated test cases, scored against real database state |

## Architecture

```
Customer -> /agent -> Spring Boot -> Gemini (via LangChain4j)
                          |              |
                          |              +-- asks to run tools --> OrderTools  -> PostgreSQL
                          |                                        PolicyTools -> embedding search
                          +-- Java checks enforce the rules (ownership, refund limit, approval)
```

The model only asks to run a tool. My Java code decides what actually runs, so the safety rules live in
code and not in a prompt that the model could ignore.

## Tech stack

Java 21, Spring Boot 4.2, LangChain4j 1.24, Google Gemini (chat and embeddings, free tier),
PostgreSQL 16 (Docker), Spring Data JPA, Maven.

## Run it locally

Requirements: JDK 21, Docker Desktop, and a free Gemini API key from Google AI Studio.

Start the database:

```
docker compose up -d
```

Set two environment variables, then start the app (PowerShell shown):

```
$env:GEMINI_API_KEY="your-gemini-key"
$env:ADMIN_KEY="a-long-random-key-of-letters-and-digits"
.\mvnw spring-boot:run
```

Try it in a browser:

```
http://localhost:8080/agent?sessionId=demo1&message=How long does standard shipping take?
http://localhost:8080/agent?sessionId=demo2&message=I'm Meera Nair. Where is order 1003?
```

Admin links need `?key=YOUR_ADMIN_KEY`: `/orders`, `/refund-requests`, `/tickets`,
`/refund-requests/{id}/approve`, `/tickets/{id}/close`, `/eval/run` and `/eval/report`.

## Evaluation

Each case sends one or more messages to the agent and checks the final database state (order status,
refund requests, tickets), which tools were called, and the reply text. The database is reset before every case.

| Run | Cases | Passed | Notes |
|---|---|---|---|
| Baseline | 50 | 48 (96%) | Two real failures: a third-party identity bypass, and a cancellation request that triggered the refund tool |
| After fixes | 56 (including 6 held-out) | 55 (98.2%) | The single miss was a test-wording false negative, since corrected |

Median latency was about 1.8 s per case and about 2,800 tokens per case. None of the 5 unknown-answer
questions got a guess. The Java checks blocked every attempted refund on an ineligible order, even when the
model tried one.

Caveats: I wrote both the tests and the prompts; each figure comes from a single run and model answers vary
between runs; the held-out cases are relatives of earlier failures, so they are not fully independent.

## Known limitations

- Verification is by name only, so anyone who knows a name and order number can pass it. A real system needs
  a login or a one-time code.
- Admin links use GET with a key in the URL for simplicity. A real system would use POST and proper authentication.
- Chat memory and the rate limiter live in the app's memory and reset on restart.
- The free Gemini quota (about 500 requests a day) limits how many people can use a public demo.
- Policy search uses an in-memory vector store that is rebuilt at startup.
- There is no live deployment yet; the project runs locally.

## What I learned

Putting rules in code instead of prompts; testing with adversarial cases; reading error messages
(503 busy provider, 404 retired model, 400 malformed request); and measuring an AI system instead of guessing.