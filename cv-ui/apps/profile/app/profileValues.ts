import type { components } from '@cv/api-client'

export type ProfileRequest = components['schemas']['ProfileRequest']
export type ProfileResponse = components['schemas']['ProfileResponse']

/** A month and year as typed, either may be blank. */
export type MonthYear = { month: string; year: string }

/** One job, as typed. `current` is 'yes' when ticked. Achievements are one a line. */
export type JobValues = {
  title: string
  company: string
  location: string
  start: MonthYear
  end: MonthYear
  current: string
  achievements: string
}

/** One qualification, as typed. */
export type StudyValues = {
  qualification: string
  institution: string
  start: MonthYear
  end: MonthYear
  grade: string
  details: string
}

/** The form's single fields: every one a string, each list one item a line (skills may also use commas). */
export type ProfileFields = {
  name: string
  targetRole: string
  yearsOfExperience: string
  location: string
  workAuthorization: string
  skills: string
  /** A summary of their experience: needed only without a job. */
  experience: string
  /** Other education or training, as text: needed only without a qualification. */
  education: string
  projects: string
  certifications: string
  languages: string
  email: string
  phone: string
  linkedin: string
  portfolio: string
}

export type ProfileValues = ProfileFields & { jobs: JobValues[]; studies: StudyValues[] }

/** By the id of the field in error, eg `name` or `jobs-0-title`. */
export type ProfileErrors = Partial<Record<string, string>>

export type ProfileFormState = {
  values: ProfileValues
  errors: ProfileErrors
  /** About the whole form, eg the api could not be reached. */
  formError?: string
  saved?: boolean
  /** The field to put the cursor in, eg the first of a job just added. */
  focus?: string
}

const noDate: MonthYear = { month: '', year: '' }

export const emptyJob: JobValues = {
  title: '',
  company: '',
  location: '',
  start: noDate,
  end: noDate,
  current: '',
  achievements: '',
}

export const emptyStudy: StudyValues = {
  qualification: '',
  institution: '',
  start: noDate,
  end: noDate,
  grade: '',
  details: '',
}

const emptyFields: ProfileFields = {
  name: '',
  targetRole: '',
  yearsOfExperience: '',
  location: '',
  workAuthorization: '',
  skills: '',
  experience: '',
  education: '',
  projects: '',
  certifications: '',
  languages: '',
  email: '',
  phone: '',
  linkedin: '',
  portfolio: '',
}

/** A new profile: one blank job and one blank qualification, ready to fill in. */
export const emptyValues: ProfileValues = {
  ...emptyFields,
  jobs: [emptyJob],
  studies: [emptyStudy],
}

// The api's limits, in ProfileRequest.
export const MAX_JOBS = 30
export const MAX_STUDIES = 20

/** The form field names of one entry's fields: `jobs-0-title`, `jobs-0-start-month`, ... */
export const jobField = (index: number, field: string) => `jobs-${index}-${field}`
export const studyField = (index: number, field: string) => `studies-${index}-${field}`

const FIELDS = Object.keys(emptyFields) as (keyof ProfileFields)[]

/** The indexes of the entries the form sent, in order, eg 0, 1 and 3. */
function indexes(data: FormData, prefix: 'jobs' | 'studies'): number[] {
  const found = new Set<number>()
  const pattern = new RegExp(`^${prefix}-(\\d+)-`)
  for (const key of data.keys()) {
    const match = pattern.exec(key)
    if (match) found.add(Number(match[1]))
  }
  return [...found].sort((a, b) => a - b)
}

export function readForm(data: FormData): ProfileValues {
  const text = (name: string) => String(data.get(name) ?? '').trim()
  const date = (name: string): MonthYear => ({
    month: text(`${name}-month`),
    year: text(`${name}-year`),
  })

  const fields = Object.fromEntries(FIELDS.map((field) => [field, text(field)])) as ProfileFields
  const jobs = indexes(data, 'jobs').map((i) => ({
    title: text(jobField(i, 'title')),
    company: text(jobField(i, 'company')),
    location: text(jobField(i, 'location')),
    start: date(jobField(i, 'start')),
    end: date(jobField(i, 'end')),
    current: text(jobField(i, 'current')),
    achievements: text(jobField(i, 'achievements')),
  }))
  const studies = indexes(data, 'studies').map((i) => ({
    qualification: text(studyField(i, 'qualification')),
    institution: text(studyField(i, 'institution')),
    start: date(studyField(i, 'start')),
    end: date(studyField(i, 'end')),
    grade: text(studyField(i, 'grade')),
    details: text(studyField(i, 'details')),
  }))
  return { ...fields, jobs, studies }
}

// The limits are the api's, in ProfileRequest, so the form never sends what the api would refuse.
type Text = {
  kind: 'text'
  max: number
  about: string
  required?: string
  pattern?: [RegExp, string]
}
type List = {
  kind: 'list'
  split: RegExp
  maxItems: number
  maxLength: number
  plural: string
  singular: string
  required?: string
}

const LINES = /\n/
const LINES_OR_COMMAS = /[\n,]/
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const WEB_ADDRESS = /^https?:\/\/\S+$/

const RULES: Record<keyof ProfileFields, Text | List> = {
  name: { kind: 'text', max: 100, about: 'Your name', required: 'Enter your name' },
  targetRole: { kind: 'text', max: 100, about: 'The role you want' },
  yearsOfExperience: { kind: 'text', max: 20, about: 'Years of experience' },
  location: { kind: 'text', max: 100, about: 'Your location' },
  workAuthorization: { kind: 'text', max: 100, about: 'Your right to work' },
  skills: {
    kind: 'list',
    split: LINES_OR_COMMAS,
    maxItems: 50,
    maxLength: 50,
    plural: 'skills',
    singular: 'skill',
    required: 'Enter at least one skill',
  },
  experience: { kind: 'text', max: 5000, about: 'Your summary' },
  education: { kind: 'text', max: 2000, about: 'Your other education' },
  projects: {
    kind: 'list',
    split: LINES,
    maxItems: 20,
    maxLength: 500,
    plural: 'projects',
    singular: 'project',
  },
  certifications: {
    kind: 'list',
    split: LINES,
    maxItems: 20,
    maxLength: 200,
    plural: 'certifications',
    singular: 'certification',
  },
  languages: {
    kind: 'list',
    split: LINES,
    maxItems: 20,
    maxLength: 50,
    plural: 'languages',
    singular: 'language',
  },
  email: {
    kind: 'text',
    max: 254,
    about: 'Your email address',
    pattern: [EMAIL, 'Enter an email address like name@example.com'],
  },
  phone: { kind: 'text', max: 30, about: 'Your phone number' },
  linkedin: {
    kind: 'text',
    max: 300,
    about: 'Your LinkedIn address',
    pattern: [WEB_ADDRESS, 'Enter your LinkedIn address, starting https://'],
  },
  portfolio: {
    kind: 'text',
    max: 300,
    about: 'Your portfolio address',
    pattern: [WEB_ADDRESS, 'Enter your portfolio address, starting https://'],
  },
}

const items = (value: string, split: RegExp) =>
  value
    .split(split)
    .map((item) => item.trim())
    .filter(Boolean)

/** What is wrong with one field, if anything. */
function problem(value: string, rule: Text | List): string | undefined {
  if (rule.kind === 'list') {
    const list = items(value, rule.split)
    if (list.length === 0) return rule.required
    if (list.length > rule.maxItems) return `Enter ${rule.maxItems} ${rule.plural} or fewer`
    if (list.some((item) => item.length > rule.maxLength))
      return `Each ${rule.singular} must be ${rule.maxLength} characters or fewer`
    return undefined
  }
  if (!value) return rule.required
  if (value.length > rule.max) return `${rule.about} must be ${rule.max} characters or fewer`
  if (rule.pattern && !rule.pattern[0].test(value)) return rule.pattern[1]
  return undefined
}

/** A required text of an entry: `what` is eg "the job title for job 2". */
function entryText(value: string, max: number, what: string, required = true) {
  if (!value) return required ? `Enter ${what}` : undefined
  if (value.length > max)
    return `${what.charAt(0).toUpperCase()}${what.slice(1)} must be ${max} characters or fewer`
  return undefined
}

const isBlank = (date: MonthYear) => !date.month && !date.year
const isBlankJob = (job: JobValues) =>
  [job.title, job.company, job.location, job.achievements, job.current].every((v) => !v) &&
  isBlank(job.start) &&
  isBlank(job.end)
const isBlankStudy = (study: StudyValues) =>
  [study.qualification, study.institution, study.grade, study.details].every((v) => !v) &&
  isBlank(study.start) &&
  isBlank(study.end)

/** `2021-03`, or `2021` with no month, as the api keeps it. Assumes the date has been checked. */
const asText = ({ month, year }: MonthYear) => (month ? `${year}-${month.padStart(2, '0')}` : year)

/** What is wrong with a month and year, if anything: `when` is eg "you started job 1". */
function dateProblem({ month, year }: MonthYear, when: string): string | undefined {
  if (!month && !year) return undefined
  if (!year) return `Enter the year ${when}`
  if (!/^\d{4}$/.test(year) || Number(year) < 1900 || Number(year) > 2100)
    return `Enter the year ${when} as 4 digits, like 2021`
  if (month && !(/^\d{1,2}$/.test(month) && Number(month) >= 1 && Number(month) <= 12))
    return `Enter the month ${when} as a number from 1 to 12`
  return undefined
}

/** Whether the end is before the start, comparing only as far as both go, so 2021 is not before 2021-03. */
function endsBeforeStart(start: MonthYear, end: MonthYear) {
  const [from, to] = [asText(start), asText(end)]
  const length = Math.min(from.length, to.length)
  return to.slice(0, length) < from.slice(0, length)
}

function jobProblems(job: JobValues, i: number): ProfileErrors {
  const n = i + 1
  const start = dateProblem(job.start, `you started job ${n}`)
  let end = job.current ? undefined : dateProblem(job.end, `you left job ${n}`)
  if (!start && !end && !job.current) {
    if (!isBlank(job.start) && isBlank(job.end))
      end = `Enter when you left job ${n}, or tick that you work there now`
    else if (!isBlank(job.start) && endsBeforeStart(job.start, job.end))
      end = `The date you left job ${n} must be after the date you started`
  }
  const achievements = items(job.achievements, LINES)
  const problems = {
    title: entryText(job.title, 100, `the job title for job ${n}`),
    company: entryText(job.company, 100, `the employer for job ${n}`),
    location: entryText(job.location, 100, `the location for job ${n}`, false),
    start,
    end,
    achievements:
      achievements.length > 20
        ? `Enter 20 achievements or fewer for job ${n}`
        : achievements.some((a) => a.length > 500)
          ? `Each achievement for job ${n} must be 500 characters or fewer`
          : undefined,
  }
  return Object.fromEntries(
    Object.entries(problems)
      .filter(([, message]) => message)
      .map(([field, message]) => [jobField(i, field), message]),
  )
}

function studyProblems(study: StudyValues, i: number): ProfileErrors {
  const n = i + 1
  const start = dateProblem(study.start, `you started education ${n}`)
  let end = dateProblem(study.end, `you finished education ${n}`)
  if (
    !start &&
    !end &&
    !isBlank(study.start) &&
    !isBlank(study.end) &&
    endsBeforeStart(study.start, study.end)
  )
    end = `The date you finished education ${n} must be after the date you started`
  const problems = {
    qualification: entryText(study.qualification, 150, `the qualification for education ${n}`),
    institution: entryText(study.institution, 150, `where you studied for education ${n}`),
    start,
    end,
    grade: entryText(study.grade, 50, `the grade for education ${n}`, false),
    details: entryText(study.details, 1000, `the details for education ${n}`, false),
  }
  return Object.fromEntries(
    Object.entries(problems)
      .filter(([, message]) => message)
      .map(([field, message]) => [studyField(i, field), message]),
  )
}

export type Validation =
  { ok: true; request: ProfileRequest } | { ok: false; errors: ProfileErrors }

/** Every problem at once, or the request to send. A job or qualification left wholly blank is left out. */
export function validate(values: ProfileValues): Validation {
  const jobs = values.jobs.map((job, i) => ({ job, i })).filter(({ job }) => !isBlankJob(job))
  const studies = values.studies
    .map((study, i) => ({ study, i }))
    .filter(({ study }) => !isBlankStudy(study))

  const errors: ProfileErrors = {}
  for (const field of FIELDS) {
    const message = problem(values[field], RULES[field])
    if (message) errors[field] = message
    // The rules across fields are said at the free text, as it is always there to fill in.
    else if (field === 'experience' && !values.experience && jobs.length === 0)
      errors.experience = 'Add a job, or write a summary of your experience'
    else if (field === 'education' && !values.education && studies.length === 0)
      errors.education = 'Add a qualification, or describe your education'
  }
  for (const { job, i } of jobs) Object.assign(errors, jobProblems(job, i))
  for (const { study, i } of studies) Object.assign(errors, studyProblems(study, i))
  if (Object.keys(errors).length > 0) return { ok: false, errors }

  const optional = (field: keyof ProfileFields) => (values[field] ? { [field]: values[field] } : {})
  const given = (key: string, value: string) => (value ? { [key]: value } : {})
  const date = (key: string, value: MonthYear) => (isBlank(value) ? {} : { [key]: asText(value) })
  return {
    ok: true,
    request: {
      name: values.name,
      skills: items(values.skills, LINES_OR_COMMAS),
      ...optional('experience'),
      ...optional('education'),
      ...optional('targetRole'),
      ...optional('yearsOfExperience'),
      ...optional('location'),
      ...optional('workAuthorization'),
      projects: items(values.projects, LINES),
      certifications: items(values.certifications, LINES),
      languages: items(values.languages, LINES),
      ...optional('email'),
      ...optional('phone'),
      ...optional('linkedin'),
      ...optional('portfolio'),
      workHistory: jobs.map(({ job }) => ({
        title: job.title,
        company: job.company,
        ...given('location', job.location),
        ...date('startDate', job.start),
        ...(job.current ? {} : date('endDate', job.end)),
        bullets: items(job.achievements, LINES),
      })),
      educationHistory: studies.map(({ study }) => ({
        qualification: study.qualification,
        institution: study.institution,
        ...date('startDate', study.start),
        ...date('endDate', study.end),
        ...given('grade', study.grade),
        ...given('details', study.details),
      })),
    },
  }
}

/** `2021-03` or `2021` as a month and year. Anything else, eg typed before dates were checked, as the year, to put right. */
function monthYear(value: string | null | undefined): MonthYear {
  if (!value) return noDate
  const match = /^(\d{4})(?:-(\d{1,2}))?$/.exec(value)
  if (!match) return { month: '', year: value }
  const [, year = '', month] = match
  return { month: month ? String(Number(month)) : '', year }
}

/**
 * The form, filled from the saved profile. The spec marks none of its fields required (springdoc does
 * not read kotlin's nullability), so a missing one is taken as blank. With no job, or no qualification,
 * one blank one is shown, ready to fill in.
 */
export function valuesFrom(profile: ProfileResponse): ProfileValues {
  const text = (value: string | null | undefined) => value ?? ''
  const list = (value: string[] | undefined, separator: string) => (value ?? []).join(separator)
  const jobs: JobValues[] = (profile.workHistory ?? []).map((job) => ({
    title: job.title,
    company: job.company,
    location: text(job.location),
    start: monthYear(job.startDate),
    end: monthYear(job.endDate),
    current: job.startDate && !job.endDate ? 'yes' : '',
    achievements: list(job.bullets, '\n'),
  }))
  const studies: StudyValues[] = (profile.educationHistory ?? []).map((study) => ({
    qualification: study.qualification,
    institution: study.institution,
    start: monthYear(study.startDate),
    end: monthYear(study.endDate),
    grade: text(study.grade),
    details: text(study.details),
  }))
  return {
    name: text(profile.name),
    targetRole: text(profile.targetRole),
    yearsOfExperience: text(profile.yearsOfExperience),
    location: text(profile.location),
    workAuthorization: text(profile.workAuthorization),
    skills: list(profile.skills, ', '),
    experience: text(profile.experience),
    education: text(profile.education),
    projects: list(profile.projects, '\n'),
    certifications: list(profile.certifications, '\n'),
    languages: list(profile.languages, '\n'),
    email: text(profile.email),
    phone: text(profile.phone),
    linkedin: text(profile.linkedin),
    portfolio: text(profile.portfolio),
    jobs: jobs.length > 0 ? jobs : [emptyJob],
    studies: studies.length > 0 ? studies : [emptyStudy],
  }
}

/** What an add or remove button asks for, from its value, eg `add-job` or `remove-study-2`. */
export type Change =
  | { kind: 'add'; entry: 'job' | 'study' }
  | { kind: 'remove'; entry: 'job' | 'study'; index: number }

export function changeFrom(intent: string): Change | undefined {
  const match = /^(add|remove)-(job|study)(?:-(\d+))?$/.exec(intent)
  if (!match) return undefined
  const entry = match[2] as 'job' | 'study'
  if (match[1] === 'add') return match[3] === undefined ? { kind: 'add', entry } : undefined
  return match[3] === undefined ? undefined : { kind: 'remove', entry, index: Number(match[3]) }
}

/**
 * The form after adding or removing a job or qualification, and where the cursor goes: to the new
 * entry's first field, or after a removal to the button that adds another. Nothing is saved.
 */
export function applyChange(values: ProfileValues, change: Change): ProfileFormState {
  const isJob = change.entry === 'job'
  const blank = isJob ? emptyJob : emptyStudy
  const list: (JobValues | StudyValues)[] = isJob ? values.jobs : values.studies
  let next: (JobValues | StudyValues)[]
  let focus: string
  if (change.kind === 'add') {
    next = list.length < (isJob ? MAX_JOBS : MAX_STUDIES) ? [...list, blank] : list
    const last = next.length - 1
    focus = isJob ? jobField(last, 'title') : studyField(last, 'qualification')
  } else {
    next = list.filter((_, i) => i !== change.index)
    // Always one to fill in.
    if (next.length === 0) next = [blank]
    focus = isJob ? 'add-job' : 'add-study'
  }
  return {
    values: isJob
      ? { ...values, jobs: next as JobValues[] }
      : { ...values, studies: next as StudyValues[] },
    errors: {},
    focus,
  }
}
