import { render, screen, within } from '@testing-library/react'
import { axe } from 'jest-axe'
import { apiClient } from '@cv/api-client'
import { requireSession } from '@cv/auth/server'
import Page, { metadata } from './page'
import type { JobMatch, JobPage } from './jobs'

jest.mock('@cv/auth/server', () => ({ requireSession: jest.fn() }))
jest.mock('@cv/api-client', () => ({ apiClient: jest.fn() }))
jest.mock('./actions', () => ({ askWhyItFits: jest.fn(), readWhyItFits: jest.fn() }))
jest.mock('./WhyItFits', () => ({ WhyItFits: () => <button>Why it fits</button> }))

const GET = jest.fn()

const match = (overrides: Partial<JobMatch> = {}): JobMatch => ({
  id: 42,
  title: 'Backend Engineer',
  company: 'Monzo',
  location: 'London or Remote (UK)',
  workplace: 'REMOTE',
  applyUrl: 'https://monzo.com/careers/42',
  matchedSkills: ['Kotlin', 'Kafka'],
  firstSeenAt: '2026-11-20T06:00:00Z',
  ...overrides,
})

const pageOf = (jobs: JobMatch[], more: Partial<JobPage> = {}): JobPage => ({
  jobs,
  page: 1,
  pageSize: 10,
  total: jobs.length,
  totalPages: jobs.length > 0 ? 1 : 0,
  ...more,
})

const apiAnswers = (data: JobPage | undefined, status = 200) =>
  GET.mockResolvedValue({ data, response: { status } })

beforeEach(() => {
  jest.mocked(requireSession).mockResolvedValue({
    user: { username: 'casey', name: 'Casey', roles: ['CANDIDATE'] },
    accessToken: 'access',
    refreshToken: 'refresh',
    expiresAt: 0,
  })
  jest.mocked(apiClient).mockReturnValue({ GET } as unknown as ReturnType<typeof apiClient>)
})

const renderPage = async (searchParams: Record<string, string> = {}) =>
  render(await Page({ searchParams: Promise.resolve(searchParams) }))

const pages = () => screen.getByRole('navigation', { name: 'Pages' })

describe('jobs page, recommended', () => {
  it("shows the candidate's matches, best first, each with where and what it asks for", async () => {
    apiAnswers(
      pageOf([match(), match({ id: 43, title: 'Data Engineer', workplace: null, location: null })]),
    )

    await renderPage()

    expect(metadata.title).toBe('Jobs for you — Skill2Career')
    expect(screen.getByRole('heading', { level: 1, name: 'Jobs for you' })).toBeInTheDocument()
    expect(screen.getByText('2 jobs')).toBeInTheDocument()
    const [first, second] = within(screen.getByRole('list', { name: 'Jobs' })).getAllByRole(
      'listitem',
    )
    expect(within(first!).getByRole('heading', { name: 'Backend Engineer' })).toBeInTheDocument()
    expect(first).toHaveTextContent('Monzo · London or Remote (UK) · Remote')
    expect(first).toHaveTextContent('Asks for Kotlin and Kafka')
    expect(second).toHaveTextContent('Monzo')
    expect(second).not.toHaveTextContent('·')
  })

  it("links to apply on the company's own site, in a new tab, saying so", async () => {
    apiAnswers(pageOf([match()]))

    await renderPage()

    const apply = screen.getByRole('link', { name: /Apply on Monzo's site/ })
    expect(apply).toHaveAttribute('href', 'https://monzo.com/careers/42')
    expect(apply).toHaveAttribute('target', '_blank')
    expect(apply).toHaveAttribute('rel', 'noopener noreferrer')
    expect(apply).toHaveTextContent('opens in a new tab')
  })

  it('offers why it fits, and a CV written for it in the CV area', async () => {
    apiAnswers(pageOf([match()]))

    await renderPage()

    expect(screen.getByRole('button', { name: 'Why it fits' })).toBeInTheDocument()
    // The CV area is another zone, so a plain link, which starts the CV there.
    expect(screen.getByRole('link', { name: /Write a CV for this job/ })).toHaveAttribute(
      'href',
      '/cv?job=42',
    )
  })

  it('asks the api for the filter and page in the url, and fills the form with it', async () => {
    apiAnswers(pageOf([]))

    await renderPage({ remoteOnly: 'on', location: ' UK ', page: '2' })

    expect(GET).toHaveBeenCalledWith('/jobs/matches', {
      params: { query: { remoteOnly: true, location: 'UK', page: 2 } },
    })
    expect(screen.getByRole('checkbox', { name: 'Remote only' })).toBeChecked()
    expect(screen.getByRole('textbox', { name: 'Location' })).toHaveValue('UK')
  })

  it('asks for no location when none is given, from the first page', async () => {
    apiAnswers(pageOf([]))

    await renderPage()

    expect(GET).toHaveBeenCalledWith('/jobs/matches', {
      params: { query: { remoteOnly: false, location: undefined, page: 1 } },
    })
    expect(screen.getByRole('checkbox', { name: 'Remote only' })).not.toBeChecked()
    expect(screen.queryByRole('textbox', { name: /Search/ })).not.toBeInTheDocument()
  })

  it('says when nothing matches, and how to find more', async () => {
    apiAnswers(pageOf([]))

    await renderPage({ remoteOnly: 'on' })

    expect(screen.getByText(/No jobs match your skills/)).toBeInTheDocument()
    expect(screen.queryByRole('list', { name: 'Jobs' })).not.toBeInTheDocument()
    expect(screen.queryByRole('navigation', { name: 'Pages' })).not.toBeInTheDocument()
  })

  it('sends a candidate with no profile to make one, or to search instead', async () => {
    apiAnswers(undefined, 404)

    await renderPage()

    expect(screen.getByRole('alert')).toHaveTextContent(
      'Save your profile to see jobs that fit it.',
    )
    // The profile is another zone, so a plain link.
    expect(screen.getByRole('link', { name: 'Go to your profile' })).toHaveAttribute(
      'href',
      '/profile',
    )
    expect(
      within(screen.getByRole('alert')).getByRole('link', { name: 'search all jobs' }),
    ).toHaveAttribute('href', '?view=search')
  })

  it('says sorry when the api fails or cannot be reached', async () => {
    apiAnswers(undefined, 500)
    await renderPage()
    expect(screen.getByRole('alert')).toHaveTextContent('Sorry, your jobs cannot be shown')

    GET.mockRejectedValue(new TypeError('fetch failed'))
    await renderPage()
    expect(screen.getAllByRole('alert').at(-1)).toHaveTextContent(
      'Sorry, your jobs cannot be shown',
    )
  })
})

describe('jobs page, choosing what to see', () => {
  it('offers the recommended jobs or a search, saying which is shown, keeping the filter', async () => {
    apiAnswers(pageOf([]))

    await renderPage({ location: 'UK', remoteOnly: 'on', page: '3' })

    const views = screen.getByRole('navigation', { name: 'Which jobs' })
    const recommended = within(views).getByRole('link', { name: 'Recommended for you' })
    expect(recommended).toHaveAttribute('aria-current', 'page')
    const search = within(views).getByRole('link', { name: 'Search all jobs' })
    expect(search).not.toHaveAttribute('aria-current')
    // A new view starts at its first page.
    expect(search).toHaveAttribute('href', '?view=search&location=UK&remoteOnly=on')
  })

  it('sends the view with the form, so filtering keeps to it', async () => {
    apiAnswers(pageOf([]))

    const { container } = await renderPage({ view: 'search', q: 'kotlin' })

    expect(container.querySelector('input[type=hidden][name=view]')).toHaveValue('search')
    expect(container.querySelector('input[name=page]')).toBeNull()
  })
})

describe('jobs page, searching', () => {
  it('asks the candidate what to search for, without asking the api for nothing', async () => {
    await renderPage({ view: 'search' })

    expect(GET).not.toHaveBeenCalled()
    expect(
      within(screen.getByRole('navigation', { name: 'Which jobs' })).getByRole('link', {
        name: 'Search all jobs',
      }),
    ).toHaveAttribute('aria-current', 'page')
    expect(screen.getByRole('textbox', { name: 'Search jobs' })).toHaveValue('')
    expect(screen.getByText(/Search every live job/)).toBeInTheDocument()
  })

  it('searches for what was typed, with the filter and page, and fills the form with it', async () => {
    apiAnswers(pageOf([match()], { page: 2, total: 11, totalPages: 2 }))

    await renderPage({ view: 'search', q: 'backend', location: 'UK', page: '2' })

    expect(GET).toHaveBeenCalledWith('/jobs/search', {
      params: { query: { q: 'backend', remoteOnly: false, location: 'UK', page: 2 } },
    })
    expect(screen.getByRole('textbox', { name: 'Search jobs' })).toHaveValue('backend')
    expect(screen.getByText('11 jobs')).toBeInTheDocument()
  })

  it('shows a job found that asks for none of their skills without saying so', async () => {
    apiAnswers(pageOf([match({ matchedSkills: [] })]))

    await renderPage({ view: 'search', q: 'designer' })

    expect(screen.getByRole('list', { name: 'Jobs' })).not.toHaveTextContent('Asks for')
  })

  it('says when nothing is found for what was typed', async () => {
    apiAnswers(pageOf([]))

    await renderPage({ view: 'search', q: 'quokka' })

    expect(screen.getByText('No live jobs match “quokka”.', { exact: false })).toBeInTheDocument()
  })
})

describe('jobs page, a page at a time', () => {
  const tenOf23 = (page: number) =>
    pageOf(
      Array.from({ length: 10 }, (_, i) => match({ id: i + 1 })),
      { page, total: 23, totalPages: 3 },
    )

  it('says which page this is, and links to the next, keeping the search', async () => {
    apiAnswers(tenOf23(1))

    await renderPage({ view: 'search', q: 'kotlin', remoteOnly: 'on' })

    expect(pages()).toHaveTextContent('Page 1 of 3')
    expect(within(pages()).queryByRole('link', { name: /Previous/ })).not.toBeInTheDocument()
    expect(within(pages()).getByRole('link', { name: /Next/ })).toHaveAttribute(
      'href',
      '?view=search&q=kotlin&remoteOnly=on&page=2',
    )
  })

  it('links back to the previous page, and to no next past the last', async () => {
    apiAnswers(tenOf23(3))

    await renderPage({ page: '3' })

    expect(pages()).toHaveTextContent('Page 3 of 3')
    expect(within(pages()).getByRole('link', { name: /Previous/ })).toHaveAttribute(
      'href',
      '?page=2',
    )
    expect(within(pages()).queryByRole('link', { name: /Next/ })).not.toBeInTheDocument()
  })

  it('links back to the first page as the bare page', async () => {
    apiAnswers(tenOf23(2))

    await renderPage({ page: '2' })

    expect(within(pages()).getByRole('link', { name: /Previous/ })).toHaveAttribute('href', '?')
  })

  it('shows no pages for a single page of jobs', async () => {
    apiAnswers(pageOf([match()]))

    await renderPage()

    expect(screen.queryByRole('navigation', { name: 'Pages' })).not.toBeInTheDocument()
  })

  it('says when a page is past the last, linking to the first', async () => {
    apiAnswers(pageOf([], { page: 9, total: 23, totalPages: 3 }))

    await renderPage({ page: '9', location: 'UK' })

    expect(screen.getByText(/There are no jobs on page 9/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Go to the first page' })).toHaveAttribute(
      'href',
      '?location=UK',
    )
  })
})

describe('jobs page, accessibility', () => {
  it('has no detectable accessibility violations, recommended or searching', async () => {
    apiAnswers(
      pageOf([match(), match({ id: 43, matchedSkills: [] })], { total: 23, totalPages: 3 }),
    )

    const { container, unmount } = await renderPage()
    expect(await axe(container)).toHaveNoViolations()
    unmount()

    const searching = await renderPage({ view: 'search', q: 'kotlin', page: '2' })
    expect(await axe(searching.container)).toHaveNoViolations()
  })
})
