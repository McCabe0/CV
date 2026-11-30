import type { components } from '@cv/api-client'

export type JobMatch = components['schemas']['JobMatchResponse']
export type JobPage = components['schemas']['JobPageResponse']
export type FitSummary = components['schemas']['FitSummaryResponse']

/** The longest place the api takes, in characters. */
export const LOCATION_MAX_LENGTH = 100
/** The longest search the api takes, in characters. */
export const QUERY_MAX_LENGTH = 200
/** The furthest page the api gives. */
const MAX_PAGE = 1000

/** The jobs that fit the candidate's profile, or those matching what they typed. */
export type View = 'recommended' | 'search'

export type Filter = {
  view: View
  /** What was typed, for a search. */
  query: string
  remoteOnly: boolean
  location: string
  /** From 1. */
  page: number
}

type SearchParams = Record<string, string | string[] | undefined>

const first = (value: string | string[] | undefined) => (Array.isArray(value) ? value[0] : value)

/** A whole page number the api gives, or the first page. */
function pageOf(value: string | undefined): number {
  const page = Number(value)
  return /^\d+$/.test(value ?? '') && page >= 1 && page <= MAX_PAGE ? page : 1
}

/**
 * The filter, from the page's url: a plain get form and plain links fill it, so it works without
 * javascript, and a search can be shared as a link. What is too long for the api is cut, and a page it
 * does not give is the first, rather than failing the page.
 */
export function readFilter(params: SearchParams): Filter {
  return {
    view: first(params.view) === 'search' ? 'search' : 'recommended',
    query: (first(params.q) ?? '').trim().slice(0, QUERY_MAX_LENGTH),
    remoteOnly: first(params.remoteOnly) === 'on',
    location: (first(params.location) ?? '').trim().slice(0, LOCATION_MAX_LENGTH),
    page: pageOf(first(params.page)),
  }
}

/** The link to the jobs as [filter] says, with the same names the form uses. */
export function hrefFor(filter: Filter): string {
  const params = new URLSearchParams()
  if (filter.view === 'search') {
    params.set('view', 'search')
    if (filter.query) params.set('q', filter.query)
  }
  if (filter.location) params.set('location', filter.location)
  if (filter.remoteOnly) params.set('remoteOnly', 'on')
  if (filter.page > 1) params.set('page', String(filter.page))
  return `?${params}`
}

const WORKPLACES: Record<string, string> = { REMOTE: 'Remote', HYBRID: 'Hybrid', ONSITE: 'On site' }

/** Where the job is done, in plain words; nothing when its board did not say. */
export const workplaceLabel = (workplace: string | null | undefined) =>
  workplace ? WORKPLACES[workplace] : undefined

/** The candidate's skills a job asks for, as a sentence. */
export function skillsLine(skills: string[]): string {
  const listed =
    skills.length > 1 ? `${skills.slice(0, -1).join(', ')} and ${skills.at(-1)}` : skills[0]
  return `Asks for ${listed}`
}
