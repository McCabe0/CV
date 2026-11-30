'use client'

import { useEffect } from 'react'
import {
  CharacterCount,
  Checkbox,
  DateField,
  ErrorSummary,
  TextArea,
  TextField,
  useErrorTitle,
  useFormAction,
  type FormError,
} from '@cv/ui'
import {
  MAX_JOBS,
  MAX_STUDIES,
  jobField,
  studyField,
  type JobValues,
  type ProfileErrors,
  type ProfileFields,
  type ProfileFormState,
  type StudyValues,
} from './profileValues'
import styles from './ProfileForm.module.css'

type Props = {
  initialState: ProfileFormState
  action: (state: ProfileFormState, data: FormData) => Promise<ProfileFormState>
}

const ONE_A_LINE = 'One a line'
const MONTH_AND_YEAR = 'For example, 3 2021'

/** A date's error is linked to its first box, the month. */
const href = (field: string) => `#${field}${/-(start|end)$/.test(field) ? '-month' : ''}`

function summaryErrors({ errors, formError }: ProfileFormState): FormError[] {
  const fields = Object.entries(errors).map(([field, message]) => ({
    href: href(field),
    message: message ?? '',
  }))
  return formError ? [{ message: formError }, ...fields] : fields
}

export function ProfileForm({ initialState, action }: Props) {
  const [state, formAction, pending] = useFormAction(action, initialState)
  const errorList = summaryErrors(state)

  useErrorTitle(errorList.length > 0)

  // After a job or qualification is added or removed, the cursor goes where the action says.
  useEffect(() => {
    if (state.focus) document.getElementById(state.focus)?.focus()
  }, [state])

  const { values, errors } = state
  const field = (name: keyof ProfileFields) => ({
    name,
    defaultValue: values[name],
    error: errors[name],
  })

  return (
    // The key resets the fields to what was saved, or to the entries after one is added or removed.
    <form key={JSON.stringify(values)} action={formAction} noValidate className={styles.form}>
      {/* Pressing enter in a field uses the form's first button: this one, not "Remove job 1". */}
      <button type="submit" className="visually-hidden" tabIndex={-1} aria-hidden="true">
        Save profile
      </button>
      <ErrorSummary errors={errorList} />
      {state.saved && (
        <p role="status" className={styles.saved}>
          Your profile has been saved. {/* The cv zone is another zone, so a plain link. */}
          <a href="/cv">Write your CV</a>
        </p>
      )}

      <section aria-labelledby="section-about" className={styles.section}>
        <h2 id="section-about">About you</h2>
        <TextField {...field('name')} label="Full name" autoComplete="name" />
        <TextField
          {...field('targetRole')}
          label="Role you want"
          hint="For example, Backend engineer"
          optional
        />
        <TextField
          {...field('yearsOfExperience')}
          label="Years of experience"
          width="short"
          optional
        />
        <TextField {...field('location')} label="Location" hint="For example, Dublin" optional />
        <TextField
          {...field('workAuthorization')}
          label="Right to work"
          hint="For example, EU citizen"
          optional
        />
        <TextArea
          {...field('skills')}
          label="Skills"
          hint="Separate them with commas or put one a line. Jobs are matched to these."
        />
      </section>

      <section aria-labelledby="section-work" className={styles.section}>
        <h2 id="section-work">Work history</h2>
        <p>Add each job you have had, most recent first. Your CV is written from these.</p>
        {values.jobs.map((job, i) => (
          <Job key={i} job={job} index={i} errors={errors} />
        ))}
        {values.jobs.length < MAX_JOBS && (
          <button
            id="add-job"
            type="submit"
            name="intent"
            value="add-job"
            className={`button-secondary ${styles.add}`}
          >
            Add another job
          </button>
        )}
        {/* The api's limit, in ProfileRequest. */}
        <CharacterCount
          {...field('experience')}
          label="Professional summary"
          hint="A few lines about you and your experience. Needed only if you add no jobs. Up to 5,000 characters."
          maxLength={5000}
        />
      </section>

      <section aria-labelledby="section-education" className={styles.section}>
        <h2 id="section-education">Education</h2>
        {values.studies.map((study, i) => (
          <Study key={i} study={study} index={i} errors={errors} />
        ))}
        {values.studies.length < MAX_STUDIES && (
          <button
            id="add-study"
            type="submit"
            name="intent"
            value="add-study"
            className={`button-secondary ${styles.add}`}
          >
            Add another qualification
          </button>
        )}
        <CharacterCount
          {...field('education')}
          label="Other education or training"
          hint="Courses or training that are not a qualification above. Needed only if you add no qualification. Up to 2,000 characters."
          maxLength={2000}
        />
      </section>

      <section aria-labelledby="section-more" className={styles.section}>
        <h2 id="section-more">More about you</h2>
        <TextArea {...field('projects')} label="Projects" hint={ONE_A_LINE} optional />
        <TextArea {...field('certifications')} label="Certifications" hint={ONE_A_LINE} optional />
        <TextArea {...field('languages')} label="Languages" hint={ONE_A_LINE} optional />
      </section>

      <section aria-labelledby="section-contact" className={styles.section}>
        <h2 id="section-contact">Contact details</h2>
        <TextField
          {...field('email')}
          label="Email address"
          type="email"
          autoComplete="email"
          spellCheck={false}
          optional
        />
        <TextField
          {...field('phone')}
          label="Phone number"
          type="tel"
          autoComplete="tel"
          width="medium"
          optional
        />
        <TextField
          {...field('linkedin')}
          label="LinkedIn"
          hint="For example, https://linkedin.com/in/your-name"
          type="url"
          spellCheck={false}
          optional
        />
        <TextField
          {...field('portfolio')}
          label="Portfolio or website"
          type="url"
          spellCheck={false}
          optional
        />
      </section>

      <button type="submit" disabled={pending}>
        Save profile
      </button>
    </form>
  )
}

type EntryProps = { index: number; errors: ProfileErrors }

/** A remove button, said with the entry it removes, eg "Remove job 2". */
function Remove({ value, what }: { value: string; what: string }) {
  return (
    <button type="submit" name="intent" value={value} className="button-secondary">
      Remove<span className="visually-hidden"> {what}</span>
    </button>
  )
}

function Job({ job, index, errors }: EntryProps & { job: JobValues }) {
  const entry = (part: string) => {
    const name = jobField(index, part)
    return { name, error: errors[name] }
  }
  return (
    <fieldset className={styles.entry}>
      <legend className={styles.legend}>Job {index + 1}</legend>
      <TextField {...entry('title')} label="Job title" defaultValue={job.title} />
      <TextField {...entry('company')} label="Employer" defaultValue={job.company} />
      <TextField {...entry('location')} label="Location" defaultValue={job.location} optional />
      <DateField
        {...entry('start')}
        legend="Start date"
        hint={MONTH_AND_YEAR}
        defaultValue={job.start}
        withoutDay
      />
      <DateField
        {...entry('end')}
        legend="End date"
        hint="Leave blank if you work here now"
        defaultValue={job.end}
        withoutDay
      />
      <Checkbox
        name={jobField(index, 'current')}
        label="I work here now"
        defaultChecked={!!job.current}
      />
      <TextArea
        {...entry('achievements')}
        label="What you did and achieved"
        hint="One a line, for example: Cut page load times by 40%"
        defaultValue={job.achievements}
        optional
      />
      <Remove value={`remove-job-${index}`} what={`job ${index + 1}`} />
    </fieldset>
  )
}

function Study({ study, index, errors }: EntryProps & { study: StudyValues }) {
  const entry = (part: string) => {
    const name = studyField(index, part)
    return { name, error: errors[name] }
  }
  return (
    <fieldset className={styles.entry}>
      <legend className={styles.legend}>Qualification {index + 1}</legend>
      <TextField
        {...entry('qualification')}
        label="Qualification"
        hint="For example, BSc Computer Science"
        defaultValue={study.qualification}
      />
      <TextField
        {...entry('institution')}
        label="School, college or university"
        defaultValue={study.institution}
      />
      <DateField
        {...entry('start')}
        legend="Start date"
        hint={MONTH_AND_YEAR}
        defaultValue={study.start}
        withoutDay
      />
      <DateField
        {...entry('end')}
        legend="End date"
        hint="Or when you expect to finish"
        defaultValue={study.end}
        withoutDay
      />
      <TextField
        {...entry('grade')}
        label="Grade"
        hint="For example, First class honours"
        defaultValue={study.grade}
        width="medium"
        optional
      />
      <TextArea
        {...entry('details')}
        label="Details"
        hint="For example, modules or a thesis"
        defaultValue={study.details}
        optional
      />
      <Remove value={`remove-study-${index}`} what={`qualification ${index + 1}`} />
    </fieldset>
  )
}
