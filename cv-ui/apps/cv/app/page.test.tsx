import { render, screen, within } from '@testing-library/react'
import { axe } from 'jest-axe'
import { apiClient } from '@cv/api-client'
import { requireSession } from '@cv/auth/server'
import type { CvSummary } from './cvRequest'
import Page, { metadata } from './page'

jest.mock('@cv/auth/server', () => ({ requireSession: jest.fn() }))
jest.mock('@cv/api-client', () => ({ apiClient: jest.fn() }))
jest.mock('./actions', () => ({ startCv: jest.fn(), deleteCv: jest.fn() }))

const GET = jest.fn()

const summary = (overrides: Partial<CvSummary> = {}): CvSummary => ({
  id: 7,
  status: 'COMPLETED',
  createdAt: '2026-11-30T09:15:00Z',
  ...overrides,
})

const apiHas = (cvs: CvSummary[] | undefined, status = 200) =>
  GET.mockResolvedValue({ data: cvs, response: { status } })

beforeEach(() => {
  jest.mocked(requireSession).mockResolvedValue({
    user: { username: 'casey', name: 'Casey', roles: ['CANDIDATE'] },
    accessToken: 'access',
    refreshToken: 'refresh',
    expiresAt: 0,
  })
  jest.mocked(apiClient).mockReturnValue({ GET } as unknown as ReturnType<typeof apiClient>)
  apiHas([])
})

const renderPage = async (searchParams: Record<string, string> = {}) =>
  render(await Page({ searchParams: Promise.resolve(searchParams) }))

const myCvs = () => screen.getByRole('region', { name: 'Your CVs' })

describe('cv home page', () => {
  it('explains what happens, and offers to write a CV', async () => {
    await renderPage()

    expect(metadata.title).toBe('Your CV — Skill2Career')
    expect(screen.getByRole('heading', { level: 1, name: 'Your CV' })).toBeInTheDocument()
    expect(screen.getByText(/written only from your profile/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Write my CV' })).toBeInTheDocument()
  })

  it('offers a CV aimed at the job chosen in the jobs area', async () => {
    await renderPage({ job: '42' })

    expect(screen.getByRole('heading', { level: 1, name: 'A CV for one job' })).toBeInTheDocument()
    expect(screen.getByText(/aimed at the job you chose/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Write a CV for this job' })).toBeInTheDocument()
  })

  it('offers a general CV when the job is not a job id', async () => {
    await renderPage({ job: '-3' })

    expect(screen.getByRole('button', { name: 'Write my CV' })).toBeInTheDocument()
  })
})

describe('cv home page, your CVs', () => {
  it("lists the candidate's CVs as the api gives them, newest first, each opening on its own page", async () => {
    apiHas([
      summary({
        id: 8,
        status: 'WRITING',
        job: { id: 42, title: 'Backend Engineer', company: 'Monzo' },
      }),
      summary({ id: 7, createdAt: '2026-11-02T10:00:00Z' }),
    ])

    await renderPage()

    expect(requireSession).toHaveBeenCalledWith('/cv')
    expect(GET).toHaveBeenCalledWith('/cv-requests')
    const [newer, older] = within(myCvs()).getAllByRole('listitem')
    expect(within(newer!).getByRole('link', { name: 'Backend Engineer at Monzo' })).toHaveAttribute(
      'href',
      '/requests/8',
    )
    expect(newer).toHaveTextContent('Being written · Asked for on 30 November 2026')
    expect(within(older!).getByRole('link', { name: 'General CV' })).toHaveAttribute(
      'href',
      '/requests/7',
    )
    expect(older).toHaveTextContent('Ready · Asked for on 2 November 2026')
  })

  it('offers to delete only a finished CV, saying which', async () => {
    apiHas([
      summary({ id: 9, status: 'AWAITING_ANSWERS' }),
      summary({ id: 8, status: 'FAILED' }),
      summary({ id: 7 }),
    ])

    await renderPage()

    const [inProgress, failed, ready] = within(myCvs()).getAllByRole('listitem')
    expect(within(inProgress!).queryByRole('button')).not.toBeInTheDocument()
    expect(within(failed!).getByRole('button', { name: 'Delete General CV' })).toBeInTheDocument()
    expect(within(ready!).getByRole('button', { name: 'Delete General CV' })).toBeInTheDocument()
  })

  it('says when there are no CVs yet', async () => {
    await renderPage()

    expect(myCvs()).toHaveTextContent('You have not asked for a CV yet.')
    expect(within(myCvs()).queryByRole('list')).not.toBeInTheDocument()
  })

  it('says sorry when the CVs cannot be loaded, still offering to write one', async () => {
    apiHas(undefined, 500)
    await renderPage()
    expect(within(myCvs()).getByRole('alert')).toHaveTextContent(
      'Sorry, your CVs cannot be shown at the moment.',
    )
    expect(screen.getByRole('button', { name: 'Write my CV' })).toBeInTheDocument()
  })

  it('says sorry when the api cannot be reached', async () => {
    GET.mockRejectedValue(new TypeError('fetch failed'))

    await renderPage()

    expect(within(myCvs()).getByRole('alert')).toBeInTheDocument()
  })

  it('confirms a CV was deleted', async () => {
    await renderPage({ deleted: '1' })

    expect(screen.getByRole('status')).toHaveTextContent('Your CV has been deleted.')
  })

  it('has no detectable accessibility violations', async () => {
    apiHas([summary({ id: 8, status: 'WRITING' }), summary()])

    const { container } = await renderPage({ deleted: '1' })

    expect(await axe(container)).toHaveNoViolations()
  })
})
