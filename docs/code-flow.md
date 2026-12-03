# How the code flows

A walk through the code, in the order it runs, for the two journeys that cross the whole system: a
candidate getting a CV, and the daily crawl of the job boards. Each step names the class and file that
does it. For why it is built this way, see `decisions/`.

## Reading the api

Every flow in `cv-api` goes through the same layers, from the outside in and back out:

```mermaid
flowchart LR
  web[adapter: inbound<br/>a Controller or listener] --> uc[application<br/>a UseCase, done by a Service]
  uc --> dom[domain<br/>the rules]
  uc --> port[application<br/>a port: an interface]
  port -.implemented by.-> out[adapter: outbound<br/>persistence, outbox, agent, llm, jobboard]
```

- **Controller** (`adapters/.../adapter/inbound/web`): takes the http call, finds who is signed in, calls one
  use case. Its `dto/` and `mapper/` keep the domain off the wire.
- **Use case** (`application/.../port/inbound`): one interface each, eg `RequestCvUseCase`. One `*Service`
  per feature implements them, eg `CvRequestService.request`. It knows the steps, not the technology.
- **Domain** (`domain/...`): the rules, as plain Kotlin. Eg `CvRequest.answered` refuses answers to a
  request that isn't waiting for them.
- **Port** (`application/.../port/outbound`): an interface the service needs, eg `CvRequestPort`,
  `InterviewerPort`, `JobBoardPort`.
- **Adapter** (`adapters/.../outbound`): implements a port with real technology: JPA, Kafka, Gemini, Greenhouse.
- **Wiring** (`app/.../wiring`): joins them up. Each role (`api`, `cv-worker`, `job-worker`) has its own
  wiring class, so a role only builds what it uses. The timers are in `app/.../schedule`.

So, to follow any feature: find its Controller or Kafka listener, then read the use case it calls, in its
feature's service. `decisions/structure.md` has the layout.

Paths below are shortened:

| short | full |
|---|---|
| `web/`, `messaging/`, `scheduler/` | `cv-api/adapters/src/main/kotlin/com/skill2career/adapter/inbound/...` |
| `persistence/`, `outbox/`, `agent/`, `llm/`, `jobboard/` | `cv-api/adapters/src/main/kotlin/com/skill2career/adapter/outbound/...` (`outbox/` is `messaging/outbox/`) |
| `application/` | `cv-api/application/src/main/kotlin/com/skill2career/application/...` |
| `domain/` | `cv-api/domain/src/main/kotlin/com/skill2career/domain/...` |
| `wiring/`, `schedule/` | `cv-api/app/src/main/kotlin/com/skill2career/app/...` |
| `cv-zone/` | `cv-ui/apps/cv/app/...` |

## A CV, from click to finished

### The whole journey

```mermaid
sequenceDiagram
  autonumber
  actor C as Candidate
  participant Z as cv zone (Next.js)
  participant A as api
  participant DB as postgres
  participant K as kafka
  participant W as cv-worker
  participant L as LLM

  C->>Z: Start a CV
  Z->>A: POST /cv-requests
  A->>DB: save request (REQUESTED) + outbox rows, one transaction
  A-->>Z: 202 Accepted, id
  Z-->>C: redirect to /cv/requests/{id}, open live stream
  DB->>K: outbox relay sends cv.requested
  K->>W: cv.requested
  W->>L: interviewer
  W->>DB: save questions (AWAITING_ANSWERS) + cv.progress
  K->>A: cv.progress
  A-->>Z: live event: the questions
  C->>Z: answers
  Z->>A: PUT /cv-requests/{id}/answers
  A->>DB: save answers (WRITING) + outbox rows
  K->>W: cv.requested
  loop up to 3 rounds
    W->>L: writer, then critic
    W->>DB: save round + cv.progress
    K->>A: cv.progress
    A-->>Z: live event: the round
  end
  W->>DB: save CV (COMPLETED) + cv.progress
  A-->>Z: live event: finished, page shows the CV
```

### The states

The whole journey is one `CvRequest` moving through five states. Every move is a function on it in
`domain/cv/model/CvRequest.kt`, and each refuses to run from the wrong state.

```mermaid
stateDiagram-v2
  [*] --> REQUESTED: requested()
  REQUESTED --> AWAITING_ANSWERS: asked(questions)
  REQUESTED --> WRITING: asked(no questions)
  AWAITING_ANSWERS --> WRITING: answered(answers)
  WRITING --> WRITING: withRound(round)
  WRITING --> COMPLETED: completed()
  REQUESTED --> FAILED: failed(reason)
  AWAITING_ANSWERS --> FAILED: failed(reason)
  WRITING --> FAILED: failed(reason)
  COMPLETED --> [*]
  FAILED --> [*]
```

### Step by step

**1. The candidate starts a CV** (in the api process)

| step | where | what |
|---|---|---|
| form posts | `cv-zone/actions.ts` → `startCv` | a Next.js server action calls the api with the candidate's token, which stays on the server |
| http in | `web/cv/CvRequestController.kt` → `request` | `POST /cv-requests`, the owner from the token |
| use case | `application/cv/service/CvRequestService.kt` → `request` | checks there is a profile (else 409) and the job, if any, is listed; makes a `CvRequest.requested` |
| save | `persistence/cv/CvRequestPersistenceAdapter.kt` → `save` | saves the request, and in **the same transaction** two outbox rows: work for `cv.requested`, and progress for `cv.progress` |
| reply | back in the Controller | `202 Accepted` with the id; the zone redirects to `/cv/requests/{id}` |

**2. The outbox reaches Kafka** (in every process)

| step | where | what |
|---|---|---|
| every 500ms | `schedule/OutboxSchedule.kt` → `relay` | runs the relay |
| send | `outbox/OutboxRelay.kt` → `relay` | takes the oldest unsent rows (`FOR UPDATE SKIP LOCKED`, so two instances never send the same one), sends each to Kafka in order, marks it sent |

**3. The page follows along** (browser → cv zone → api)

| step | where | what |
|---|---|---|
| page | `cv-zone/requests/[id]/page.tsx` | loads the request and shows what its status needs: questions, progress or the CV |
| live | `cv-zone/CvProgress.tsx` | while `REQUESTED` or `WRITING`, opens an `EventSource` on the zone's own route |
| pass through | `cv-zone/requests/[id]/events/route.ts` | calls the api's stream with the token, so the token never reaches the browser |
| stream | `web/cv/CvRequestController.kt` → `events`, `web/cv/ProgressStreams.kt` → `open` | sends the request as it is now, then keeps the stream open |
| on a change | `messaging/CvProgressListener.kt` → `ProgressStreams.changed` | every api instance reads every `cv.progress` (its own consumer group), and pushes the latest request to the streams it holds |
| reload | `cv-zone/CvProgress.tsx` | once the status needs the candidate or is final, closes the stream and refreshes the page |

**4. The interviewer asks** (in the cv-worker)

| step | where | what |
|---|---|---|
| message in | `messaging/CvWorkListener.kt` → `onWork` | reads `cv.requested`; skips an event id already in `processed_events` |
| use case | `application/cv/service/CvWritingService.kt` → `advance` | takes the request as far as it can go without the candidate |
| interview | → `interview` | only if `REQUESTED`; asks the `InterviewerPort` for up to 5 questions |
| agent | `agent/LlmInterviewer.kt` | builds the prompt from the profile (`agent/prompt/Prompts.kt`), asks for json that fits a schema |
| one call | `agent/AgentCall.kt` → `ask` | calls the LLM; an unusable answer is asked for once more, then the agent fails |
| LLM | `llm/GeminiClient.kt` or `llm/ClaudeClient.kt` | the http call, chosen in `llm/LlmClientFactory.kt` by `llm.provider` |
| save | `CvRequestPersistenceAdapter.save` | `AWAITING_ANSWERS` with the questions, plus a progress row, so the page shows them |

If the interviewer asks nothing, the request goes straight to `WRITING`, and `advance` carries on to step 6
in the same message.

**5. The candidate answers** (in the api)

| step | where | what |
|---|---|---|
| form posts | `cv-zone/actions.ts` → `answerQuestions` | checks lengths, then `PUT /cv-requests/{id}/answers` |
| use case | `application/cv/service/CvRequestService.kt` → `answer` | `CvRequest.answered` (a question left out is skipped); saves the answers to the **profile** as facts, so the next CV reuses them; saves the request as `WRITING` with work queued |

**6. The writer and critic** (in the cv-worker, a new `cv.requested` message)

| step | where | what |
|---|---|---|
| use case | `application/cv/service/CvWritingService.kt` → `write` | only if `WRITING`; loops while `needsAnotherRound` |
| each round | same | `WriterPort.write(brief)`, then `CriticPort.review(brief, draft)`; saves the round, which sends progress |
| agents | `agent/LlmWriter.kt`, `agent/LlmCritic.kt` | the writer follows `agent/guide/FileCvGuide.kt` for the target role, and after round 1 the critic's feedback |
| rounds | `domain/cv/model/CvRequest.kt` → `needsAnotherRound` | stops when the critic approves, or after 3 rounds |
| finish | `CvRequest.completed` | the approved draft, else the best scoring one; `COMPLETED` |

Each round is saved as it finishes, so if the worker restarts mid-CV, the next try carries on from the last
saved round rather than starting again.

### When it goes wrong

| what | where | then |
|---|---|---|
| the LLM is down, rate limited or overloaded (`LlmUnavailable`) | `messaging/CvWorkListener.kt`, `@RetryableTopic` | the message is retried on `cv.requested.retry`, 30s apart, 4 tries in all |
| every try failed | `CvWorkListener.parked` → `application/cv/service/CvWritingService.kt` → `giveUp` | the message is parked on `cv.requested.dlq`; the request is `FAILED`: "Our writing service is busy right now..." |
| the LLM answers, but unusably (`AgentFailure`) | `agent/AgentCall.kt`, then the use case | asked once more; then the request is `FAILED` at once, with the reason, as retrying won't help |
| the profile was deleted meanwhile | `CvWritingService.interview`, `.write` | `FAILED`: "The profile was deleted" |
| a message arrives twice | `CvWorkListener.onWork` | skipped by its event id; and each use case does nothing to a request already past its state |

## The daily crawl

```mermaid
sequenceDiagram
  autonumber
  participant S as job-worker scheduler
  participant DB as postgres
  participant K as kafka
  participant J as job-worker
  participant B as job board

  S->>DB: claim today (one row per day)
  S->>DB: one outbox row per tracked company
  DB->>K: outbox relay sends jobs.crawl
  K->>J: jobs.crawl (one company)
  J->>B: fetch the company's jobs
  J->>DB: reconcile jobs + record the crawl
```

| step | where | what |
|---|---|---|
| each hour | `schedule/CrawlSchedule.kt` → `check` | a minute after start, then hourly (`jobs.crawl.*` in `application.yml`) |
| claim | `scheduler/CrawlScheduler.kt` → `run`, `application/job/service/CrawlService.kt` → `schedule` | the first job-worker to insert today's row in `crawl_runs` wins; it queues one crawl per tracked company, through the outbox (`outbox/OutboxCrawlQueue.kt`) |
| message in | `messaging/JobCrawlListener.kt` → `onCrawl` | one company per message, so crawls spread over the job-workers |
| use case | `application/job/service/CrawlService.kt` → `crawl` | picks the `JobBoardPort` for the company's board |
| board | `jobboard/GreenhouseBoard.kt`, `LeverBoard.kt`, `AshbyBoard.kt`, `WorkableBoard.kt` | fetches the board's json, as `JobPosting`s |
| reconcile | `domain/job/service/JobReconciler.kt` → `reconcile` | new jobs added, changed ones updated, ones gone from the board closed |
| record | `persistence/job/CrawlResultPersistenceAdapter.kt` | how it went, for the admin zone |
| failure | `JobCrawlListener` | recorded as failed, retried 3 times a minute apart, then parked on `jobs.crawl.dlq`; the company's jobs stay as they were until tomorrow |

`local/crawl-now.sh` and the admin zone's "crawl now" queue a crawl straight away, instead of waiting for
the daily one.

## Matching jobs

No Kafka here: the jobs zone asks, and the api answers from its own copy of the jobs.

| step | where | what |
|---|---|---|
| http in | `web/job/JobMatchController.kt` → `GET /jobs/matches` | with the remote only and location filters |
| use case | `application/job/service/JobMatchService.kt` → `match` | reads the candidate's skills from their profile |
| search | `persistence/job/JobIndexPersistenceAdapter.kt` | postgres full text search: the 200 best text matches for any of the skills |
| rank | `domain/job/service/JobMatcher.kt` → `rank` | the domain's scoring of skills matched; the best 50 are shown |

"Why does this fit me?" works like a small CV request: `web/job/JobFitController.kt` saves a fit summary and
queues it on `jobs.fit`, the cv-worker writes it in `messaging/FitWorkListener.kt` with `agent/LlmFitExplainer.kt`,
and it is kept, so each job is explained once per candidate.

## Where to start reading

1. `domain/cv/model/CvRequest.kt`: the states and rules. Short, and everything else serves it.
2. `application/cv/service/CvRequestService.kt` and `CvWritingService.kt`: every step of a CV, in
   about 150 lines, with no framework code.
3. `messaging/CvWorkListener.kt` and `persistence/cv/CvRequestPersistenceAdapter.kt`: how those steps are driven
   by Kafka and saved with the outbox.
4. `wiring/CvWorkerWiring.kt`: how it is all joined up for one role.
