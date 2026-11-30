## context
The first version sent one fixed prompt to Gemini and used whatever came back. The CV was only as good
as that prompt, and nothing checked it: invented facts, vague bullets and missed keywords got through.

## decision
Three agents, in two stages, in the `cv-worker` role. Each is a small class with one job, and none knows
which LLM it talks to.

### stage 1: the interviewer
Reads the profile and finds what a strong CV needs but the profile does not say: a bullet with no
number, a skill with no evidence, a gap in dates, a target role with no matching experience. It asks the
user up to five questions (should it ask more, the first five are kept). The user answers, or skips, in
the profile zone. The answers are saved to the profile as facts the user gave, so a later CV, eg one
tailored to a job, reuses them, and the interviewer does not ask again what they already say. Skipping
is always allowed, so a CV is never blocked on it.

### stage 2: the writer and the critic
```
profile + answers ──→ writer ──draft──→ critic ──approved──→ CV
                        ↑                  │
                        └────feedback──────┘   (up to 3 rounds)
```
- the writer drafts the CV from the profile, the user's answers and, after the first round, the
  critic's feedback.
- the critic scores the draft against a rubric and returns structured feedback, never prose to be
  parsed:
  - every claim is in the profile or the answers (no invented employers, dates, numbers or skills)
  - bullets show impact, with numbers where the profile has them
  - the target role's keywords are present, for applicant tracking systems
  - the summary is specific to this person and role
- the loop ends when the critic approves, or after 3 rounds, when the best scoring draft is kept.
- every round is stored: the draft, the score and the feedback. So the ui can show the agents at work,
  and a bad CV can be traced to the round that made it.

The prompts are built each time from the profile, the answers and the last feedback. There is no
stored prompt to go stale.

## the ports
The application owns the loop and its rules, and sees each agent as a port:
```kotlin
interface Interviewer { fun questionsFor(profile: Profile): List<Question> }
interface Writer { fun write(brief: Brief): Cv }
interface Critic { fun review(brief: Brief, draft: Cv): Review }
```
The adapters implement them with an LLM: each builds its prompt, asks for json against a schema and
reads the answer. So the application stays pure kotlin with no json library, and its tests use plain
fakes. (Decided 2026-11-22, in place of agents in the application on an `LlmClient` port.)

Under the agents, in the adapters:
```kotlin
interface LlmClient {
    fun complete(request: LlmRequest): LlmResponse
}
```
`LlmRequest` holds a system instruction, the messages and a json schema for the answer. A response that
does not fit the schema is a failure, retried once, not a guess.

Two adapters, chosen by `llm.provider=gemini|claude`. One contract test suite runs against both, each
against wiremock playing that provider's api, so changing provider is a tested change of setting.
The interviewer, writer and critic can each use a different provider or model
(`llm.writer.provider`, `llm.critic.model`, ...), so a cheaper model can critique a stronger one's work,
if wanted. Blank, an agent takes `llm.provider` and `llm.model`; on a provider of its own, it takes that
provider's default model, never `llm.model`. Agents on the same provider and model share one client.

### decision: a quicker model for the critic and interviewer (2026-11-30)
A CV is up to 7 calls one after another, each needing the one before, so a second api does not run
them at once: the time goes down only if the calls are quicker. The writer's draft is what the
candidate gets, so it stays on the stronger model; the critic (3 of the 7 calls) and the interviewer
move to `gemini-flash-lite-latest` in `.env.example`, which answers sooner. One `GEMINI_API_KEY` covers
both. The risk is a weaker critic approving more, or flagging less; the round limit and the rubric are
unchanged, so it is a setting to change back if reviews get worse.

## decision: a CV for one job (slice 5)
A CV request can name a listed job (`jobId`); without one it is a general CV, aimed at the profile's
target role. The same loop writes both. For a job, the `Brief` carries it, and:
- the writer is told to aim at it: the summary written for it, the skills and bullets it asks for put
  first, and its keywords used where the facts support them.
- the critic checks its keywords too (MISSING_KEYWORD), and a summary not written for it
  (GENERIC_SUMMARY).
- the job is shown in its own `<job>` tags, as the fit summary shows it, and both are told it is never a
  source of facts about the candidate: a claim found only in the job is an INVENTED_FACT.
- the interviewer is not shown the job: its questions fill gaps in the profile, which every CV reuses.
- a job that stops being listed while its CV is written is still aimed at: the candidate asked for it.
  Starting a CV for a job no longer listed is refused.

## costs
- up to 7 LLM calls per CV (1 interviewer, 3 writer, 3 critic), against 1 before. Mitigated by the
  round limit, and by the critic usually approving by round 2.
- json schema output depends on the provider supporting it. Both do today.
