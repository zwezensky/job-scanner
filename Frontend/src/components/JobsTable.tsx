import type { ApplicationStatus, JobResult } from '../api/types.ts'
import type { JobSort, SortColumn } from '../jobs/sortJobs.ts'
import JobNotes from './JobNotes.tsx'

const COLUMN_COUNT = 8

const shortDateFormat = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric' })

interface JobsTableProps {
  jobs: JobResult[]
  sort: JobSort
  onSortClick: (column: SortColumn) => void
  onSavedClick: (job: JobResult) => void
  onDescriptionClick: (job: JobResult) => void
  onNotesSave: (job: JobResult, notes: string | null) => void
  onApplicationStatusChange: (job: JobResult, applicationStatus: ApplicationStatus | null) => void
}

export default function JobsTable({ jobs, sort, onSortClick, onSavedClick, onDescriptionClick, onNotesSave, onApplicationStatusChange }: JobsTableProps) {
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
        <JobRows
          key={job.id}
          job={job}
          onSavedClick={onSavedClick}
          onDescriptionClick={onDescriptionClick}
          onNotesSave={onNotesSave}
          onApplicationStatusChange={onApplicationStatusChange}
        />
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
  onDescriptionClick: (job: JobResult) => void
  onNotesSave: (job: JobResult, notes: string | null) => void
  onApplicationStatusChange: (job: JobResult, applicationStatus: ApplicationStatus | null) => void
}

function JobRows({ job, onSavedClick, onDescriptionClick, onNotesSave, onApplicationStatusChange }: JobRowsProps) {
  const isDimmed = job.excludeReason !== null || job.applicationStatus === 'REJECTED'

  return (
    <tbody className={isDimmed ? 'dimmed' : undefined}>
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
        <td>
          {!job.seen && <span className="unseen-dot" role="img" aria-label="Unseen" title="Unseen" />}
          {job.company}
        </td>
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
        <td>
          <ApplicationStatusPicker job={job} onChange={(applicationStatus) => onApplicationStatusChange(job, applicationStatus)} />
        </td>
      </tr>
      <tr className="job-details">
        <td colSpan={COLUMN_COUNT}>
          {job.excludeReason && <p>Excluded: {job.excludeReason}</p>}
          {job.fit && <p>Fit: {job.fit}</p>}
          {job.watch && <p>Watch: {job.watch}</p>}
          <p>
            <button type="button" className="link-button" onClick={() => onDescriptionClick(job)}>Show description</button>
          </p>
          <JobNotes notes={job.notes} onSave={(notes) => onNotesSave(job, notes)} />
        </td>
      </tr>
    </tbody>
  )
}

interface ApplicationStatusPickerProps {
  job: JobResult
  onChange: (applicationStatus: ApplicationStatus | null) => void
}

function ApplicationStatusPicker({ job, onChange }: ApplicationStatusPickerProps) {
  return (
    <>
      <select
        className="status-select"
        aria-label="Application status"
        value={job.applicationStatus ?? ''}
        onChange={(event) => onChange(event.target.value === '' ? null : (event.target.value as ApplicationStatus))}
      >
        <option value="">—</option>
        <option value="APPLIED">Applied</option>
        <option value="REJECTED">Rejected</option>
      </select>
      {job.appliedAt && <div className="applied-date">{formatAppliedDate(job.appliedAt)}</div>}
    </>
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
  return postedAt === null ? 'Not listed' : shortDateFormat.format(new Date(postedAt))
}

// "Dec 3 · 12d ago", so a job that never replied stands out.
function formatAppliedDate(appliedAt: string): string {
  const applied = new Date(appliedAt)
  const daysAgo = Math.floor((Date.now() - applied.getTime()) / (24 * 60 * 60 * 1000))
  return `${shortDateFormat.format(applied)} · ${daysAgo === 0 ? 'today' : `${daysAgo}d ago`}`
}
