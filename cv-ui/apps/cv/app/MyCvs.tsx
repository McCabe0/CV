import Link from 'next/link'
import { deleteCv } from './actions'
import { cvTitle, isFinished, madeOn, statusLabel, type CvSummary } from './cvRequest'
import { DeleteCvForm } from './forms'
import styles from './MyCvs.module.css'

/** The candidate's CVs, newest first: each opens on its own page, and a finished one can be deleted. */
export function MyCvs({ cvs }: { cvs: CvSummary[] | 'failed' }) {
  return (
    <section aria-labelledby="my-cvs" className={styles.section}>
      <h2 id="my-cvs">Your CVs</h2>
      {cvs === 'failed' ? (
        <p role="alert" className={styles.problem}>
          Sorry, your CVs cannot be shown at the moment. Try again later.
        </p>
      ) : cvs.length === 0 ? (
        <p>You have not asked for a CV yet. The ones you ask for are kept here.</p>
      ) : (
        <ul className={styles.list}>
          {cvs.map((cv) => (
            <MyCv key={cv.id} cv={cv} />
          ))}
        </ul>
      )}
    </section>
  )
}

function MyCv({ cv }: { cv: CvSummary }) {
  const title = cvTitle(cv)
  return (
    <li className={styles.cv}>
      <div>
        <h3>
          <Link href={`/requests/${cv.id}`}>{title}</Link>
        </h3>
        <p className={styles.meta}>
          <span className={styles.status} data-status={cv.status}>
            {statusLabel(cv.status)}
          </span>{' '}
          · Asked for on {madeOn(cv.createdAt)}
        </p>
      </div>
      {isFinished(cv.status) && <DeleteCvForm action={deleteCv.bind(null, cv.id)} title={title} />}
    </li>
  )
}
