import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { axe } from 'jest-axe'
import { ProfileForm } from './ProfileForm'
import { emptyJob, emptyValues, type ProfileFormState } from './profileValues'

const initial: ProfileFormState = { values: { ...emptyValues, name: 'Casey' }, errors: {} }

const renderForm = (state = initial, action = jest.fn(async () => state)) =>
  render(<ProfileForm initialState={state} action={action} />)

describe('ProfileForm', () => {
  beforeEach(() => {
    document.title = 'Your profile — Skill2Career'
  })

  it('is in sections', () => {
    renderForm()

    expect(screen.getAllByRole('heading', { level: 2 }).map((h) => h.textContent)).toEqual([
      'About you',
      'Work history',
      'Education',
      'More about you',
      'Contact details',
    ])
  })

  it('asks for each field, with the optional ones marked', () => {
    renderForm()

    for (const name of [
      'Full name',
      'Role you want (optional)',
      'Years of experience (optional)',
      'Location (optional)',
      'Right to work (optional)',
      'Skills',
      'Professional summary',
      'Other education or training',
      'Projects (optional)',
      'Certifications (optional)',
      'Languages (optional)',
      'Email address (optional)',
      'Phone number (optional)',
      'LinkedIn (optional)',
      'Portfolio or website (optional)',
    ]) {
      // A job has a location too.
      expect(screen.getAllByRole('textbox', { name })[0]).toBeInTheDocument()
    }
  })

  it('says the limit of the long boxes, and counts the characters left as the user types', async () => {
    renderForm()

    expect(screen.getByText('Up to 5,000 characters.', { exact: false })).toBeInTheDocument()
    await userEvent.type(
      screen.getByRole('textbox', { name: 'Professional summary' }),
      'Five years.',
    )
    expect(screen.getByText('You have 4,989 characters remaining')).toBeInTheDocument()
    expect(screen.getByText('You have 2,000 characters remaining')).toBeInTheDocument()
  })

  it('asks about each job, with a month and year for its dates', () => {
    renderForm()

    const job = within(screen.getByRole('group', { name: 'Job 1' }))
    for (const name of [
      'Job title',
      'Employer',
      'Location (optional)',
      'What you did and achieved (optional)',
    ]) {
      expect(job.getByRole('textbox', { name })).toBeInTheDocument()
    }
    const start = within(job.getByRole('group', { name: 'Start date' }))
    expect(start.getAllByRole('textbox').map((box) => box.getAttribute('name'))).toEqual([
      'jobs-0-start-month',
      'jobs-0-start-year',
    ])
    expect(job.getByRole('checkbox', { name: 'I work here now' })).not.toBeChecked()
    expect(job.getByRole('button', { name: 'Remove job 1' })).toHaveAttribute(
      'value',
      'remove-job-0',
    )
  })

  it('asks about each qualification', () => {
    renderForm()

    const study = within(screen.getByRole('group', { name: 'Qualification 1' }))
    expect(study.getByRole('textbox', { name: 'Qualification' })).toBeInTheDocument()
    expect(
      study.getByRole('textbox', { name: 'School, college or university' }),
    ).toBeInTheDocument()
    expect(study.getByRole('textbox', { name: 'Grade (optional)' })).toBeInTheDocument()
  })

  it('shows each saved job, ticked when current', () => {
    renderForm({
      ...initial,
      values: {
        ...initial.values,
        jobs: [
          { ...emptyJob, title: 'Lead', current: 'yes' },
          { ...emptyJob, title: 'Engineer' },
        ],
      },
    })

    const second = within(screen.getByRole('group', { name: 'Job 2' }))
    expect(second.getByRole('textbox', { name: 'Job title' })).toHaveValue('Engineer')
    expect(within(screen.getByRole('group', { name: 'Job 1' })).getByRole('checkbox')).toBeChecked()
  })

  it('asks the action to add a job, sending what was typed', async () => {
    const action = jest.fn(async () => initial)
    renderForm(initial, action)

    await userEvent.type(screen.getByRole('textbox', { name: 'Job title' }), 'Engineer')
    await userEvent.click(screen.getByRole('button', { name: 'Add another job' }))

    const data = (action.mock.calls[0] as unknown as [ProfileFormState, FormData])[1]
    expect(data.get('intent')).toBe('add-job')
    expect(data.get('jobs-0-title')).toBe('Engineer')
  })

  it('saves, not removes, when enter is pressed in a field', async () => {
    const action = jest.fn(async () => initial)
    renderForm(initial, action)

    await userEvent.type(screen.getByRole('textbox', { name: 'Full name' }), '{Enter}')

    const data = (action.mock.calls[0] as unknown as [ProfileFormState, FormData])[1]
    expect(data.get('intent')).toBeNull()
  })

  it('puts the cursor where the action says, eg in a job just added', () => {
    renderForm({
      ...initial,
      values: { ...initial.values, jobs: [emptyJob, emptyJob] },
      focus: 'jobs-1-title',
    })

    expect(
      within(screen.getByRole('group', { name: 'Job 2' })).getByRole('textbox', {
        name: 'Job title',
      }),
    ).toHaveFocus()
  })

  it('links a problem with a date to its first box', () => {
    renderForm({
      ...initial,
      errors: { 'jobs-0-start': 'Enter the year you started job 1' },
    })

    expect(screen.getByRole('link', { name: 'Enter the year you started job 1' })).toHaveAttribute(
      'href',
      '#jobs-0-start-month',
    )
    expect(document.getElementById('jobs-0-start-month')).toBeInTheDocument()
  })

  it('starts with what was entered', () => {
    renderForm()

    expect(screen.getByRole('textbox', { name: 'Full name' })).toHaveValue('Casey')
  })

  it('sends the form to the action', async () => {
    const action = jest.fn(async () => initial)
    renderForm(initial, action)

    await userEvent.type(screen.getByRole('textbox', { name: 'Skills' }), 'Kotlin')
    await userEvent.click(screen.getByRole('button', { name: 'Save profile' }))

    const data = (action.mock.calls[0] as unknown as [ProfileFormState, FormData])[1]
    expect(data.get('skills')).toBe('Kotlin')
  })

  it('lists the problems, linked to their fields, and marks the title', () => {
    renderForm({ ...initial, errors: { skills: 'Enter at least one skill' } })

    expect(screen.getByRole('link', { name: 'Enter at least one skill' })).toHaveAttribute(
      'href',
      '#skills',
    )
    expect(screen.getByRole('textbox', { name: 'Skills' })).toHaveAccessibleDescription(
      expect.stringContaining('Enter at least one skill'),
    )
    expect(document.title).toBe('Error: Your profile — Skill2Career')
  })

  it('shows a problem with the whole form', () => {
    renderForm({
      ...initial,
      formError: 'Sorry, your profile could not be saved. Try again later.',
    })

    expect(
      screen.getByText('Sorry, your profile could not be saved. Try again later.'),
    ).toBeInTheDocument()
  })

  it('says when the profile was saved, and offers the next step, a CV', () => {
    renderForm({ ...initial, saved: true })

    expect(screen.getByRole('status')).toHaveTextContent('Your profile has been saved.')
    // The cv zone is another zone, so a plain link.
    expect(screen.getByRole('link', { name: 'Write your CV' })).toHaveAttribute('href', '/cv')
  })

  it('has no detectable accessibility violations, with errors or without', async () => {
    const { container, rerender } = renderForm()
    expect(await axe(container)).toHaveNoViolations()

    rerender(
      <ProfileForm
        initialState={{ ...initial, errors: { name: 'Enter your name' } }}
        action={jest.fn()}
      />,
    )
    expect(await axe(container)).toHaveNoViolations()
  })
})
