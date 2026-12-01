import type { components } from '@cv/api-client'

export type CvRequest = components['schemas']['CvRequestResponse']
export type Question = components['schemas']['QuestionResponse']
export type Round = components['schemas']['RoundResponse']
export type Cv = components['schemas']['Cv']
export type Status = CvRequest['status']
export type CvSummary = components['schemas']['CvSummaryResponse']

/** Completed or failed: nothing more will change. */
export const isFinished = (status: Status) => status === 'COMPLETED' || status === 'FAILED'

/** What a CV is for, as its name in a list: the job it is aimed at, or a general CV. */
export const cvTitle = ({ job }: CvSummary) =>
  job ? `${job.title} at ${job.company}` : 'General CV'

const LABELS: Record<Status, string> = {
  REQUESTED: 'Starting',
  AWAITING_ANSWERS: 'Questions for you',
  WRITING: 'Being written',
  COMPLETED: 'Ready',
  FAILED: 'Failed',
}

/** Where a CV is, in a word or two, for a list. */
export const statusLabel = (status: Status) => LABELS[status]

const DAY = new Intl.DateTimeFormat('en-GB', {
  day: 'numeric',
  month: 'long',
  year: 'numeric',
  timeZone: 'Europe/London',
})

/** The day a CV was asked for, eg 30 November 2026, in UK time. */
export const madeOn = (createdAt: string) => DAY.format(new Date(createdAt))

/** Where the request is, in a sentence the candidate reads while they wait. */
export function statusLine(request: CvRequest): string {
  const last = request.rounds.at(-1)
  switch (request.status) {
    case 'REQUESTED':
      return 'The interviewer is reading your profile.'
    case 'AWAITING_ANSWERS':
      return 'A few questions will make your CV stronger.'
    case 'WRITING':
      return last
        ? `The critic scored draft ${last.number} at ${last.score} out of 100. The writer is improving it.`
        : 'The writer is drafting your CV.'
    case 'COMPLETED':
      return 'Your CV is ready.'
    case 'FAILED':
      return 'Sorry, your CV could not be written.'
  }
}

/** The form field for a question's answer. */
export const answerField = (question: Question) => `answer-${question.id}`

/** The longest answer the api takes, in characters. Long enough for a detailed answer. */
export const ANSWER_MAX_LENGTH = 2000

const count = (n: number) => n.toLocaleString('en-GB')

/** Each answer over the limit, by its field, saying how long it is. Counted as sent: trimmed. */
export function answerErrors(data: FormData, questions: Question[]): Record<string, string> {
  return Object.fromEntries(
    readAnswers(data, questions)
      .filter(({ text }) => (text?.length ?? 0) > ANSWER_MAX_LENGTH)
      .map(({ questionId, text }) => [
        `answer-${questionId}`,
        `Keep this answer to ${count(ANSWER_MAX_LENGTH)} characters. It has ${count(text!.length)}.`,
      ]),
  )
}

/** An answer to each question, trimmed. A blank one is a skip, which is always allowed. */
export function readAnswers(data: FormData, questions: Question[]) {
  return questions.map((question) => {
    const text = String(data.get(answerField(question)) ?? '').trim()
    return { questionId: question.id, text: text || null }
  })
}

/** What was typed, to give back with an error. */
export function typedAnswers(data: FormData, questions: Question[]): Record<string, string> {
  return Object.fromEntries(
    questions.map((question) => [
      answerField(question),
      String(data.get(answerField(question)) ?? ''),
    ]),
  )
}
