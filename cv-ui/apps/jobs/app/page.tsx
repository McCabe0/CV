import type { Metadata } from 'next'
import { apiClient } from '@cv/api-client'
import { requireSession } from '@cv/auth/server'
import { askWhyItFits, readWhyItFits } from './actions'
import { BASE_PATH } from './basePath'
import {
  LOCATION_MAX_LENGTH,
  QUERY_MAX_LENGTH,
  hrefFor,
  readFilter,
  skillsLine,
  workplaceLabel,
  type Filter,
  type JobMatch,
  type JobPage,
  type View,
} from './jobs'
import styles from './jobs.module.css'
import { WhyItFits } from './WhyItFits'

// The layout's title template only applies to nested pages, so the zone's root gives its full title.
export const metadata: Metadata = { title: 'Jobs for you — Skill2Career' }

type Props = { searchParams: Promise<Record<string, string | string[] | undefined>> }

/**
 * Live jobs from the companies' own boards, ten a page: those that ask for the candidate's skills, best
 * first, or those matching what they search for. Everything is a link or a get form, so it works without
 * javascript and any page can be shared.
 */
export default async function Page({ searchParams }: Props) {
  const filter = readFilter(await searchParams)
  const { accessToken } = await requireSession(BASE_PATH)
  const loaded = await load(accessToken, filter)

  return (
    <>
      <p className="eyebrow">Matched to your skills</p>
      <h1>Jobs for you</h1>
      <p className={styles.intro}>
        Live jobs from companies&apos; own job boards. Each links to the company&apos;s own site to
        apply.
      </p>
      <Views filter={filter} />
      <FilterForm filter={filter} />
      <Loaded loaded={loaded} filter={filter} />
    </>
  )
}

const VIEWS: { view: View; label: string }[] = [
  { view: 'recommended', label: 'Recommended for you' },
  { view: 'search', label: 'Search all jobs' },
]

/** Which jobs to see. Links, so each view has its own address; a new view starts at its first page. */
function Views({ filter }: { filter: Filter }) {
  return (
    <nav aria-label="Which jobs" className={styles.views}>
      {VIEWS.map(({ view, label }) => (
        <a
          key={view}
          href={hrefFor({ ...filter, view, page: 1 })}
          aria-current={filter.view === view ? 'page' : undefined}
        >
          {label}
        </a>
      ))}
    </nav>
  )
}

/** A plain get form, so it works without javascript and a search can be shared as a link. */
function FilterForm({ filter }: { filter: Filter }) {
  const searching = filter.view === 'search'
  return (
    <form
      method="get"
      className={styles.filter}
      role="search"
      aria-label={searching ? 'Search jobs' : 'Filter jobs'}
    >
      {/* Sent with the form, so filtering keeps to this view. No page: a new filter starts at the first. */}
      <input type="hidden" name="view" value={filter.view} />
      {searching && (
        <div className={styles.query}>
          <label htmlFor="q">Search jobs</label>
          <p id="q-hint" className={styles.hint}>
            For example backend engineer, or &quot;data platform&quot; -manager
          </p>
          <input
            id="q"
            name="q"
            type="text"
            defaultValue={filter.query}
            maxLength={QUERY_MAX_LENGTH}
            aria-describedby="q-hint"
          />
        </div>
      )}
      <div className={styles.place}>
        <label htmlFor="location">Location</label>
        <p id="location-hint" className={styles.hint}>
          For example London, or UK
        </p>
        <input
          id="location"
          name="location"
          type="text"
          defaultValue={filter.location}
          maxLength={LOCATION_MAX_LENGTH}
          aria-describedby="location-hint"
        />
      </div>
      <div className={styles.checkbox}>
        <input
          id="remoteOnly"
          name="remoteOnly"
          type="checkbox"
          defaultChecked={filter.remoteOnly}
        />
        <label htmlFor="remoteOnly">Remote only</label>
      </div>
      <button type="submit">{searching ? 'Search' : 'Show jobs'}</button>
    </form>
  )
}

type Loaded = JobPage | 'no-profile' | 'no-search' | 'failed'

function Loaded({ loaded, filter }: { loaded: Loaded; filter: Filter }) {
  switch (loaded) {
    case 'no-profile':
      return (
        <p role="alert" className={styles.problem}>
          Save your profile to see jobs that fit it.{' '}
          {/* The profile is another zone, so a plain link. */}
          <a href="/profile">Go to your profile</a>, or{' '}
          <a href={hrefFor({ ...filter, view: 'search', page: 1 })}>search all jobs</a>.
        </p>
      )
    case 'failed':
      return (
        <p role="alert" className={styles.problem}>
          Sorry, your jobs cannot be shown at the moment. Try again later.
        </p>
      )
    case 'no-search':
      return (
        <p>
          Search every live job, not only those that fit your skills: by title, technology or
          anything in the job&apos;s description.
        </p>
      )
    default:
      return <Results page={loaded} filter={filter} />
  }
}

function Results({ page, filter }: { page: JobPage; filter: Filter }) {
  if (page.jobs.length === 0) {
    if (page.total > 0) {
      return (
        <p>
          There are no jobs on page {filter.page}.{' '}
          <a href={hrefFor({ ...filter, page: 1 })}>Go to the first page</a>
        </p>
      )
    }
    return filter.view === 'search' ? (
      <p>
        No live jobs match “{filter.query}”. Try other words, or another location, or without remote
        only.
      </p>
    ) : (
      <p>
        No jobs match your skills here yet. Try another location, or without remote only. Adding
        skills to your profile finds more.
      </p>
    )
  }
  return (
    <>
      <p className={styles.count}>{page.total === 1 ? '1 job' : `${page.total} jobs`}</p>
      <ul className={styles.jobs} aria-label="Jobs">
        {page.jobs.map((match) => (
          <Job key={match.id} match={match} />
        ))}
      </ul>
      <Pages page={page} filter={filter} />
    </>
  )
}

/** Previous and next, as links, so each page has its own address. Nothing for a single page. */
function Pages({ page, filter }: { page: JobPage; filter: Filter }) {
  if (page.totalPages <= 1) return null
  return (
    <nav aria-label="Pages" className={styles.pages}>
      {page.page > 1 ? (
        <a href={hrefFor({ ...filter, page: page.page - 1 })} rel="prev">
          ← Previous<span className="visually-hidden"> page</span>
        </a>
      ) : (
        <span />
      )}
      <p>
        Page {page.page} of {page.totalPages}
      </p>
      {page.page < page.totalPages ? (
        <a href={hrefFor({ ...filter, page: page.page + 1 })} rel="next">
          Next<span className="visually-hidden"> page</span> →
        </a>
      ) : (
        <span />
      )}
    </nav>
  )
}

function Job({ match }: { match: JobMatch }) {
  const where = [match.company, match.location, workplaceLabel(match.workplace)].filter(Boolean)
  return (
    <li className={styles.job}>
      {/* The company's initial, drawn by css from the attribute, so it is not read out. */}
      <div className={styles.head} data-initial={match.company.charAt(0).toUpperCase()}>
        <div>
          <h2>{match.title}</h2>
          <p className={styles.meta}>{where.join(' · ')}</p>
        </div>
      </div>
      {/* A job found by search may ask for none of their skills. */}
      {match.matchedSkills.length > 0 && (
        <p className={styles.skills}>{skillsLine(match.matchedSkills)}</p>
      )}
      <WhyItFits
        ask={askWhyItFits.bind(null, match.id)}
        read={readWhyItFits.bind(null, match.id)}
      />
      <div className={styles.actions}>
        <a href={match.applyUrl} target="_blank" rel="noopener noreferrer" className="button-link">
          Apply on {match.company}&apos;s site
          <span className="visually-hidden"> (opens in a new tab)</span>
        </a>
        {/* The CV area is another zone, so a plain link, which starts the CV there. */}
        <a href={`/cv?job=${match.id}`} className="button-secondary">
          Write a CV for this job<span className="visually-hidden">: {match.title}</span>
        </a>
      </div>
    </li>
  )
}

async function load(accessToken: string, filter: Filter): Promise<Loaded> {
  const where = {
    remoteOnly: filter.remoteOnly,
    location: filter.location || undefined,
    page: filter.page,
  }
  try {
    const client = apiClient(accessToken)
    if (filter.view === 'search') {
      if (!filter.query) return 'no-search'
      const { data } = await client.GET('/jobs/search', {
        params: { query: { q: filter.query, ...where } },
      })
      return data ?? 'failed'
    }
    const { data, response } = await client.GET('/jobs/matches', { params: { query: where } })
    if (data) return data
    return response.status === 404 ? 'no-profile' : 'failed'
  } catch {
    return 'failed'
  }
}
