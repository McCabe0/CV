import {
  applyChange,
  changeFrom,
  emptyJob,
  emptyStudy,
  emptyValues,
  readForm,
  validate,
  valuesFrom,
  type JobValues,
  type ProfileValues,
  type StudyValues,
} from './profileValues'

const valid: ProfileValues = {
  ...emptyValues,
  name: 'Casey Candidate',
  skills: 'Kotlin, SQL',
  experience: 'Five years building APIs.',
  education: 'BSc Computer Science',
}

const errorsFor = (values: Partial<ProfileValues>) => {
  const result = validate({ ...valid, ...values })
  return result.ok ? {} : result.errors
}

describe('readForm', () => {
  it('reads every field, trimming what was typed, and blank for one left out', () => {
    const data = new FormData()
    data.set('name', '  Casey  ')
    data.set('skills', 'Kotlin')

    expect(readForm(data)).toEqual({
      ...emptyValues,
      name: 'Casey',
      skills: 'Kotlin',
      jobs: [],
      studies: [],
    })
  })

  it('reads each job and qualification in order, by the index in its fields', () => {
    const data = new FormData()
    data.set('jobs-3-title', 'Lead')
    data.set('jobs-0-title', ' Engineer ')
    data.set('jobs-0-company', 'Acme')
    data.set('jobs-0-start-month', '3')
    data.set('jobs-0-start-year', '2021')
    data.set('jobs-0-current', 'yes')
    data.set('jobs-0-achievements', 'Shipped it\nFixed it')
    data.set('studies-0-qualification', 'BSc')
    data.set('studies-0-end-year', '2018')

    const { jobs, studies } = readForm(data)

    expect(jobs).toEqual([
      {
        ...emptyJob,
        title: 'Engineer',
        company: 'Acme',
        start: { month: '3', year: '2021' },
        current: 'yes',
        achievements: 'Shipped it\nFixed it',
      },
      { ...emptyJob, title: 'Lead' },
    ])
    expect(studies).toEqual([
      { ...emptyStudy, qualification: 'BSc', end: { month: '', year: '2018' } },
    ])
  })
})

describe('validate', () => {
  it('makes the request from a valid form, leaving out what was not given', () => {
    expect(validate(valid)).toEqual({
      ok: true,
      request: {
        name: 'Casey Candidate',
        skills: ['Kotlin', 'SQL'],
        experience: 'Five years building APIs.',
        education: 'BSc Computer Science',
        projects: [],
        certifications: [],
        languages: [],
        workHistory: [],
        educationHistory: [],
      },
    })
  })

  it('takes skills by comma or line, and the other lists by line, as a project can have commas', () => {
    const result = validate({
      ...valid,
      skills: 'Kotlin,\nSQL\n\n Docker ',
      projects: 'Built a CV writer, with agents\nA job matcher',
      certifications: 'AWS Developer',
      languages: 'English\nIrish',
    })

    expect(result.ok && result.request).toMatchObject({
      skills: ['Kotlin', 'SQL', 'Docker'],
      projects: ['Built a CV writer, with agents', 'A job matcher'],
      certifications: ['AWS Developer'],
      languages: ['English', 'Irish'],
    })
  })

  it('sends the optional details that were given', () => {
    const result = validate({
      ...valid,
      targetRole: 'Backend engineer',
      yearsOfExperience: '5',
      location: 'Dublin',
      workAuthorization: 'EU citizen',
      email: 'casey@example.com',
      phone: '+353 1 234 5678',
      linkedin: 'https://linkedin.com/in/casey',
      portfolio: 'https://casey.dev',
    })

    expect(result.ok && result.request).toMatchObject({
      targetRole: 'Backend engineer',
      yearsOfExperience: '5',
      location: 'Dublin',
      workAuthorization: 'EU citizen',
      email: 'casey@example.com',
      phone: '+353 1 234 5678',
      linkedin: 'https://linkedin.com/in/casey',
      portfolio: 'https://casey.dev',
    })
  })

  it.each([
    ['name', '', 'Enter your name'],
    ['skills', ' , ', 'Enter at least one skill'],
    ['experience', '', 'Add a job, or write a summary of your experience'],
    ['education', '', 'Add a qualification, or describe your education'],
  ] as const)('needs %s', (field, value, message) => {
    expect(errorsFor({ [field]: value })).toEqual({ [field]: message })
  })

  it.each([
    ['name', 101, 'Your name must be 100 characters or fewer'],
    ['experience', 5001, 'Your summary must be 5000 characters or fewer'],
    ['education', 2001, 'Your other education must be 2000 characters or fewer'],
    ['targetRole', 101, 'The role you want must be 100 characters or fewer'],
    ['yearsOfExperience', 21, 'Years of experience must be 20 characters or fewer'],
    ['location', 101, 'Your location must be 100 characters or fewer'],
    ['workAuthorization', 101, 'Your right to work must be 100 characters or fewer'],
    ['phone', 31, 'Your phone number must be 30 characters or fewer'],
  ] as const)('limits %s to what the api accepts', (field, length, message) => {
    expect(errorsFor({ [field]: 'a'.repeat(length) })).toEqual({ [field]: message })
  })

  it.each([
    [
      'skills',
      Array.from({ length: 51 }, (_, i) => `skill${i}`).join(','),
      'Enter 50 skills or fewer',
    ],
    ['skills', 'a'.repeat(51), 'Each skill must be 50 characters or fewer'],
    [
      'projects',
      Array.from({ length: 21 }, (_, i) => `p${i}`).join('\n'),
      'Enter 20 projects or fewer',
    ],
    ['projects', 'a'.repeat(501), 'Each project must be 500 characters or fewer'],
    [
      'certifications',
      Array.from({ length: 21 }, (_, i) => `c${i}`).join('\n'),
      'Enter 20 certifications or fewer',
    ],
    ['certifications', 'a'.repeat(201), 'Each certification must be 200 characters or fewer'],
    [
      'languages',
      Array.from({ length: 21 }, (_, i) => `l${i}`).join('\n'),
      'Enter 20 languages or fewer',
    ],
    ['languages', 'a'.repeat(51), 'Each language must be 50 characters or fewer'],
  ] as const)('limits the %s list to what the api accepts', (field, value, message) => {
    expect(errorsFor({ [field]: value })).toEqual({ [field]: message })
  })

  // At the limit is allowed: only past it is too long. A field with a format of its own may still be
  // wrong for that, so only its length is checked here.
  it.each([
    ['name', 100],
    ['experience', 5000],
    ['education', 2000],
    ['targetRole', 100],
    ['yearsOfExperience', 20],
    ['location', 100],
    ['workAuthorization', 100],
    ['phone', 30],
  ] as const)('takes %s at exactly its limit, %i characters', (field, length) => {
    expect(errorsFor({ [field]: 'a'.repeat(length) })[field] ?? '').not.toMatch(/or fewer$/)
  })

  it.each([
    ['skills', 50, ',', 50],
    ['projects', 20, '\n', 500],
    ['certifications', 20, '\n', 200],
    ['languages', 20, '\n', 50],
  ] as const)(
    'takes the %s list at exactly its limits, %i of them, each as long as allowed',
    (field, count, separator, length) => {
      const many = Array.from({ length: count }, (_, i) => `${i}`.padEnd(5, 'x')).join(separator)
      const longest = 'a'.repeat(length)

      expect(errorsFor({ [field]: many })).toEqual({})
      expect(errorsFor({ [field]: longest })).toEqual({})
    },
  )

  it.each(['casey', 'casey@', '@example.com', 'casey example@example.com'])(
    'needs a real email address: %s',
    (email) => {
      expect(errorsFor({ email })).toEqual({
        email: 'Enter an email address like name@example.com',
      })
    },
  )

  it.each([
    ['linkedin', 'linkedin.com/in/casey', 'Enter your LinkedIn address, starting https://'],
    ['portfolio', 'ftp://casey.dev', 'Enter your portfolio address, starting https://'],
    ['portfolio', 'https://casey .dev', 'Enter your portfolio address, starting https://'],
  ] as const)('needs a web address for %s: %s', (field, value, message) => {
    expect(errorsFor({ [field]: value })).toEqual({ [field]: message })
  })

  it('reports every problem at once', () => {
    expect(Object.keys(errorsFor({ name: '', education: '', email: 'x' }))).toEqual([
      'name',
      'education',
      'email',
    ])
  })
})

const job: JobValues = {
  ...emptyJob,
  title: 'Backend engineer',
  company: 'Acme',
  location: 'Dublin',
  start: { month: '3', year: '2021' },
  end: { month: '', year: '2023' },
  achievements: 'Built the payments api\n\nCut costs by 20%',
}

const study: StudyValues = {
  ...emptyStudy,
  qualification: 'BSc Computer Science',
  institution: 'Trinity College Dublin',
  start: { month: '9', year: '2014' },
  end: { month: '6', year: '2018' },
  grade: 'First',
}

const withJobs = (...jobs: JobValues[]) => ({ ...valid, experience: '', jobs })
const withStudies = (...studies: StudyValues[]) => ({ ...valid, education: '', studies })

describe('validate, jobs and education', () => {
  it('sends each job, with its dates as the api keeps them and an achievement a line', () => {
    const result = validate(withJobs(job))

    expect(result.ok && result.request.workHistory).toEqual([
      {
        title: 'Backend engineer',
        company: 'Acme',
        location: 'Dublin',
        startDate: '2021-03',
        endDate: '2023',
        bullets: ['Built the payments api', 'Cut costs by 20%'],
      },
    ])
  })

  it('leaves out the end date of a job they work at now', () => {
    const result = validate(withJobs({ ...job, end: { month: '', year: '2023' }, current: 'yes' }))

    expect(result.ok && result.request.workHistory[0]).not.toHaveProperty('endDate')
  })

  it('sends each qualification, leaving out what was not given', () => {
    const result = validate(withStudies({ ...study, grade: '', start: { month: '', year: '' } }))

    expect(result.ok && result.request.educationHistory).toEqual([
      {
        qualification: 'BSc Computer Science',
        institution: 'Trinity College Dublin',
        endDate: '2018-06',
      },
    ])
  })

  it('takes a job instead of a summary, and a qualification instead of other education', () => {
    expect(validate({ ...withJobs(job), education: '', studies: [study] }).ok).toBe(true)
  })

  it('leaves out a job or qualification left wholly blank', () => {
    const result = validate({ ...valid, jobs: [emptyJob, job], studies: [emptyStudy] })

    expect(result.ok && result.request.workHistory).toHaveLength(1)
    expect(result.ok && result.request.educationHistory).toEqual([])
  })

  it('needs the title and employer of a job, and says which job', () => {
    expect(errorsFor({ jobs: [job, { ...emptyJob, location: 'Cork' }] })).toEqual({
      'jobs-1-title': 'Enter the job title for job 2',
      'jobs-1-company': 'Enter the employer for job 2',
    })
  })

  it('needs the qualification and where it was studied', () => {
    expect(errorsFor({ studies: [{ ...emptyStudy, grade: 'First' }] })).toEqual({
      'studies-0-qualification': 'Enter the qualification for education 1',
      'studies-0-institution': 'Enter where you studied for education 1',
    })
  })

  it.each([
    [{ month: '3', year: '' }, 'Enter the year you started job 1'],
    [{ month: '', year: '21' }, 'Enter the year you started job 1 as 4 digits, like 2021'],
    [{ month: '13', year: '2021' }, 'Enter the month you started job 1 as a number from 1 to 12'],
  ])('needs a real start date: %o', (start, message) => {
    expect(errorsFor({ jobs: [{ ...job, start }] })).toEqual({ 'jobs-0-start': message })
  })

  it('needs an end date, or the tick that they work there now', () => {
    expect(errorsFor({ jobs: [{ ...job, end: { month: '', year: '' } }] })).toEqual({
      'jobs-0-end': 'Enter when you left job 1, or tick that you work there now',
    })
    expect(errorsFor({ jobs: [{ ...job, end: { month: '', year: '' }, current: 'yes' }] })).toEqual(
      {},
    )
  })

  it('needs the end after the start, comparing only as far as both go', () => {
    expect(errorsFor({ jobs: [{ ...job, end: { month: '2', year: '2021' } }] })).toEqual({
      'jobs-0-end': 'The date you left job 1 must be after the date you started',
    })
    expect(errorsFor({ jobs: [{ ...job, end: { month: '', year: '2021' } }] })).toEqual({})
    expect(errorsFor({ studies: [{ ...study, end: { month: '', year: '2013' } }] })).toEqual({
      'studies-0-end': 'The date you finished education 1 must be after the date you started',
    })
  })

  it('limits the achievements of a job to what the api accepts', () => {
    const many = Array.from({ length: 21 }, (_, i) => `a${i}`).join('\n')

    expect(errorsFor({ jobs: [{ ...job, achievements: many }] })).toEqual({
      'jobs-0-achievements': 'Enter 20 achievements or fewer for job 1',
    })
    expect(errorsFor({ jobs: [{ ...job, achievements: 'a'.repeat(501) }] })).toEqual({
      'jobs-0-achievements': 'Each achievement for job 1 must be 500 characters or fewer',
    })
  })

  it('limits the text of a job and a qualification', () => {
    expect(errorsFor({ jobs: [{ ...job, title: 'a'.repeat(101) }] })).toEqual({
      'jobs-0-title': 'The job title for job 1 must be 100 characters or fewer',
    })
    expect(errorsFor({ studies: [{ ...study, grade: 'a'.repeat(51) }] })).toEqual({
      'studies-0-grade': 'The grade for education 1 must be 50 characters or fewer',
    })
  })
})

describe('changeFrom', () => {
  it.each([
    ['add-job', { kind: 'add', entry: 'job' }],
    ['add-study', { kind: 'add', entry: 'study' }],
    ['remove-job-2', { kind: 'remove', entry: 'job', index: 2 }],
    ['remove-study-0', { kind: 'remove', entry: 'study', index: 0 }],
  ])('reads %s', (intent, change) => {
    expect(changeFrom(intent)).toEqual(change)
  })

  it.each(['', 'save', 'add-job-1', 'remove-job', 'remove-cat-1'])('ignores %p', (intent) => {
    expect(changeFrom(intent)).toBeUndefined()
  })
})

describe('applyChange', () => {
  const values = { ...valid, jobs: [job, { ...job, title: 'Second' }] }

  it('adds a blank job and puts the cursor in its title, keeping what was typed', () => {
    const state = applyChange(values, { kind: 'add', entry: 'job' })

    expect(state.values.jobs).toEqual([...values.jobs, emptyJob])
    expect(state.values.name).toBe('Casey Candidate')
    expect(state.focus).toBe('jobs-2-title')
    expect(state.errors).toEqual({})
  })

  it('removes a job and puts the cursor on the button to add another', () => {
    const state = applyChange(values, { kind: 'remove', entry: 'job', index: 0 })

    expect(state.values.jobs.map((j) => j.title)).toEqual(['Second'])
    expect(state.focus).toBe('add-job')
  })

  it('always leaves one qualification to fill in', () => {
    const state = applyChange(
      { ...valid, studies: [study] },
      { kind: 'remove', entry: 'study', index: 0 },
    )

    expect(state.values.studies).toEqual([emptyStudy])
    expect(state.focus).toBe('add-study')
  })

  it('adds no more than the api accepts', () => {
    const full = { ...valid, jobs: Array.from({ length: 30 }, () => job) }

    expect(applyChange(full, { kind: 'add', entry: 'job' }).values.jobs).toHaveLength(30)
  })
})

describe('valuesFrom', () => {
  it('fills the form from a saved profile', () => {
    expect(
      valuesFrom({
        id: 1,
        name: 'Casey',
        skills: ['Kotlin', 'SQL'],
        experience: 'Lots',
        education: 'Some',
        targetRole: 'Engineer',
        projects: ['One', 'Two'],
        certifications: [],
        languages: ['English'],
        email: 'casey@example.com',
        workHistory: [],
        educationHistory: [],
      }),
    ).toEqual({
      ...emptyValues,
      name: 'Casey',
      skills: 'Kotlin, SQL',
      experience: 'Lots',
      education: 'Some',
      targetRole: 'Engineer',
      projects: 'One\nTwo',
      languages: 'English',
      email: 'casey@example.com',
    })
  })

  it('fills each job and qualification, ticking a job with no end date as current', () => {
    const values = valuesFrom({
      id: 1,
      name: 'Casey',
      skills: [],
      projects: [],
      certifications: [],
      languages: [],
      workHistory: [
        {
          title: 'Engineer',
          company: 'Acme',
          startDate: '2021-03',
          bullets: ['Shipped it', 'Fixed it'],
        },
      ],
      educationHistory: [
        { qualification: 'BSc', institution: 'TCD', endDate: '2018', grade: 'First' },
      ],
    })

    expect(values.jobs).toEqual([
      {
        ...emptyJob,
        title: 'Engineer',
        company: 'Acme',
        start: { month: '3', year: '2021' },
        current: 'yes',
        achievements: 'Shipped it\nFixed it',
      },
    ])
    expect(values.studies).toEqual([
      {
        ...emptyStudy,
        qualification: 'BSc',
        institution: 'TCD',
        end: { month: '', year: '2018' },
        grade: 'First',
      },
    ])
  })
})
