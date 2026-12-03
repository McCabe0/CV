## context
`cv-api` was hexagonal in its Gradle modules, but not inside them. Files held many types, such as
`JobPorts.kt` with 12. Use cases were one-method classes grouped by theme, such as `CandidateUseCases`.
Web responses exposed domain types and built themselves from them. One feature was spread across
`domain/cv`, `application/cv`, `adapter/web/cv` and `adapter/persistence/cv`, under different names in
each. The code was hard to navigate: you could not find a class from its file name, or tell a class's
role from its package.

## decision: hexagonal inside the modules too
The Gradle modules stay as they are (`architecture.md`). Inside them, every feature (cv, job, profile)
has the same named folders, so a class's package says which side of the hexagon it is on and what it does.

```
cv-api/
├─ domain/<feature>/
│  ├─ model/          the domain objects and their rules
│  └─ service/        domain rules over many objects (JobReconciler, JobMatcher)
│
├─ application/<feature>/
│  ├─ port/inbound/   the use cases, as interfaces: RequestCvUseCase, FindProfileUseCase
│  ├─ port/outbound/  what the core needs from outside: CvRequestPort, InterviewerPort
│  ├─ service/        implements port/inbound using port/outbound: CvRequestService
│  ├─ model/          read models the use cases return: CvListing, CompanyHealth
│  └─ exception/      what a use case refuses with: CvRequestNotFound
│
├─ adapters/
│  ├─ inbound/        DRIVING: these call port/inbound
│  │  ├─ web/<feature>/
│  │  │  ├─ *Controller, *ExceptionHandler
│  │  │  ├─ dto/request/, dto/response/
│  │  │  └─ mapper/     domain → dto
│  │  ├─ web/common/    ApiExceptionHandler, security/
│  │  ├─ messaging/     kafka listeners, and message/ for what they read
│  │  └─ scheduler/
│  └─ outbound/       DRIVEN: these implement port/outbound
│     ├─ persistence/<feature>/
│     │  ├─ *PersistenceAdapter
│     │  ├─ entity/, repository/
│     │  └─ mapper/     entity ⇄ domain
│     ├─ persistence/common/converter/
│     ├─ messaging/outbox/
│     ├─ agent/       the LLM agents behind InterviewerPort, WriterPort, CriticPort, FitExplainerPort
│     ├─ llm/         LlmClient and its Gemini and Claude clients
│     └─ jobboard/    one JobBoardPort per applicant tracking system
│
└─ app/               config/, role/, schedule/, wiring/: Spring Boot, the roles, the timers that drive
                     the scheduled adapters, and which bean is which
```

## rules
- One public type per file, named after it.
- Controllers, listeners and schedulers depend only on `port/inbound`, never on a service class.
- Services implement `port/inbound` and depend only on `port/outbound` and the domain.
- Outbound adapters implement `port/outbound`, and never call a service.
- Use cases are one interface each, and one service per feature implements its use cases.
  `CvRequestService` implements `RequestCvUseCase`, `FindCvRequestUseCase` and the rest, so a caller
  sees only the one it needs. Worker-side work gets its own service, such as `CvWritingService`.
- DTOs carry no logic, and never expose a domain type. A response with `cv: Cv` becomes
  `cv: CvResponse`. Mappers are the only place DTOs and domain objects meet, and the same goes for
  entities. A DTO's JSON keeps its shape, as cv-ui is typed from the OpenAPI spec.
- Names say the role: `*UseCase`, `*Port`, `*Service`, `*Controller`, `*Request` and `*Response`,
  `*Entity`, `*Repository`, `*Mapper`, `*PersistenceAdapter`.
- Tests mirror the class they test, in the same package: `CvRequestServiceTest`.

## consequences
- Finding a class is finding its name. Its folder tells you its role.
- The use case interfaces let a controller test fake just the use case it calls.
- There are more files, but each one is small, and none mixes two roles.

## why `inbound` and `outbound`, not `in` and `out`
`in` is a reserved word in Kotlin, so a package named `in` has to be written as `` port.`in` `` in every
import. `inbound` and `outbound` mean the same and need no quoting.
