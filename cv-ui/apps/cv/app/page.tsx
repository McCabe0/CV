import type { Metadata } from 'next'
import { apiClient } from '@cv/api-client'
import { requireSession } from '@cv/auth/server'
import { startCv } from './actions'
import { BASE_PATH } from './basePath'
import type { CvSummary } from './cvRequest'
import { StartCvForm } from './forms'
import { MyCvs } from './MyCvs'
import styles from './MyCvs.module.css'

// The layout's title template only applies to nested pages, so the zone's root gives its full title.
export const metadata: Metadata = { title: 'Your CV — Skill2Career' }

type Params = Record<string, string | string[] | undefined>
type Props = { searchParams: Promise<Params> }

const first = (value: string | string[] | undefined) => (Array.isArray(value) ? value[0] : value)

/** The job chosen in the jobs area, which links here with ?job=42; none for a general CV. */
function jobIdFrom(job: string | string[] | undefined): number | undefined {
  const jobId = Number(first(job))
  return Number.isInteger(jobId) && jobId > 0 ? jobId : undefined
}

export default async function Page({ searchParams }: Props) {
  const params = await searchParams
  const jobId = jobIdFrom(params.job)
  const { accessToken } = await requireSession(BASE_PATH)
  const cvs = await loadCvs(accessToken)

  return (
    <>
      {first(params.deleted) && (
        <p role="status" className={styles.done}>
          Your CV has been deleted.
        </p>
      )}
      <h1>{jobId ? 'A CV for one job' : 'Your CV'}</h1>
      <p>
        Your CV is written only from your profile
        {jobId ? ', aimed at the job you chose: its summary, skills and keywords' : ''}. First an
        interviewer may ask you a few questions about what your profile does not say. Then a writer
        drafts your CV, and a critic checks every claim against your profile until it is ready. It
        takes a minute or two.
      </p>
      <StartCvForm action={startCv} jobId={jobId} />
      <MyCvs cvs={cvs} />
    </>
  )
}

async function loadCvs(accessToken: string): Promise<CvSummary[] | 'failed'> {
  try {
    const { data } = await apiClient(accessToken).GET('/cv-requests')
    return data ?? 'failed'
  } catch {
    return 'failed'
  }
}
