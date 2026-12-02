import type { JobResult } from '../api/types.ts'

const COLUMN_COUNT = 7

const postedDateFormat = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric' })

interface JobsTableProps {
  jobs: JobResult[]
}

export default function JobsTable({ jobs }: JobsTableProps) {
  return (
    <table className="data-table jobs-table">
      <thead>
        <tr>
          <th>Score</th>
          <th>Company</th>
          <th>Title</th>
          <th>Location</th>
          <th>Pay</th>
          <th>Posted</th>
          <th>Status</th>
        </tr>
      </thead>
      {jobs.map((job) => (
        <JobRows key={job.id} job={job} />
      ))}
    </table>
  )
}

// One tbody per job, so its two rows can be styled as a unit.
function JobRows({ job }: { job: JobResult }) {
  return (
    <tbody className={job.excludeReason ? 'excluded' : undefined}>
      <tr>
        <td>{formatScore(job)}</td>
        <td>{job.company}</td>
        <td>
          <a href={job.url} target="_blank" rel="noreferrer">
            {job.title}
          </a>
        </td>
        <td className="location" title={job.location ?? undefined}>
          {job.location ?? 'Not listed'}
        </td>
        <td className="nowrap">{job.payRange}</td>
        <td className="nowrap">{formatPostedDate(job.postedAt)}</td>
        <td>{job.status === 'SENT' ? 'Sent' : 'New'}</td>
      </tr>
      <tr className="job-details">
        <td colSpan={COLUMN_COUNT}>
          {job.excludeReason && <p>Excluded: {job.excludeReason}</p>}
          {job.fit && <p>Fit: {job.fit}</p>}
          {job.watch && <p>Watch: {job.watch}</p>}
        </td>
      </tr>
    </tbody>
  )
}

function formatScore(job: JobResult): string {
  switch (job.scoringStatus) {
    case 'SCORED':
      return String(job.score)
    case 'NEEDS_REVIEW':
      return 'Needs review'
    case 'UNSCORED':
      return 'Not scored'
  }
}

function formatPostedDate(postedAt: string | null): string {
  return postedAt === null ? 'Not listed' : postedDateFormat.format(new Date(postedAt))
}
