import type { JobResult } from '../api/types.ts'
import type { JobSort, SortColumn } from '../jobs/sortJobs.ts'
import JobNotes from './JobNotes.tsx'

const COLUMN_COUNT = 8

const postedDateFormat = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric' })

interface JobsTableProps {
  jobs: JobResult[]
  sort: JobSort
  onSortClick: (column: SortColumn) => void
  onSavedClick: (job: JobResult) => void
  onNotesSave: (job: JobResult, notes: string | null) => void
}

export default function JobsTable({ jobs, sort, onSortClick, onSavedClick, onNotesSave }: JobsTableProps) {
  const sortableHeaderProps = { sort, onSortClick }

  return (
    <table className="data-table jobs-table">
      <thead>
        <tr>
          <th aria-label="Saved" />
          <SortableHeader column="score" label="Score" {...sortableHeaderProps} />
          <SortableHeader column="company" label="Company" {...sortableHeaderProps} />
          <th>Title</th>
          <th>Location</th>
          <th>Pay</th>
          <SortableHeader column="posted" label="Posted" {...sortableHeaderProps} />
          <th>Status</th>
        </tr>
      </thead>
      {jobs.map((job) => (
        <JobRows key={job.id} job={job} onSavedClick={onSavedClick} onNotesSave={onNotesSave} />
      ))}
    </table>
  )
}

interface SortableHeaderProps {
  column: SortColumn
  label: string
  sort: JobSort
  onSortClick: (column: SortColumn) => void
}

function SortableHeader({ column, label, sort, onSortClick }: SortableHeaderProps) {
  const isSorted = sort.column === column
  const ariaSort = isSorted ? (sort.direction === 'asc' ? 'ascending' : 'descending') : undefined
  return (
    <th aria-sort={ariaSort}>
      <button type="button" className="sort-button" onClick={() => onSortClick(column)}>
        {label}
        {isSorted && <span aria-hidden="true">{sort.direction === 'asc' ? ' ▲' : ' ▼'}</span>}
      </button>
    </th>
  )
}

interface JobRowsProps {
  job: JobResult
  onSavedClick: (job: JobResult) => void
  onNotesSave: (job: JobResult, notes: string | null) => void
}

function JobRows({ job, onSavedClick, onNotesSave }: JobRowsProps) {
  return (
    <tbody className={job.excludeReason ? 'excluded' : undefined}>
      <tr>
        <td>
          <button
            type="button"
            className="save-button"
            aria-label="Save job"
            aria-pressed={job.saved}
            onClick={() => onSavedClick(job)}
          >
            {job.saved ? '★' : '☆'}
          </button>
        </td>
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
          <JobNotes notes={job.notes} onSave={(notes) => onNotesSave(job, notes)} />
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
