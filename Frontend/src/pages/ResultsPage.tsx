import { useState } from 'react'
import { useJobs, useMarkJobsSeen, useRunNow, useSavedJobs, useSetJobApplicationStatus, useSetJobNotes, useSetJobSaved, useSettings, useUnseenJobs } from '../api/queries.ts'
import type { JobResult, RunResult } from '../api/types.ts'
import JobDescriptionDrawer from '../components/JobDescriptionDrawer.tsx'
import JobsTable from '../components/JobsTable.tsx'
import LastRunStatus from '../components/LastRunStatus.tsx'
import SegmentedPicker from '../components/SegmentedPicker.tsx'
import { ANY_SCORE, RESULTS_VIEWS, type ResultsView, useResultsView, WINDOW_DAYS_OPTIONS } from '../hooks/useResultsView.ts'
import { applyJobFilters } from '../jobs/applyJobFilters.ts'
import { sortJobs } from '../jobs/sortJobs.ts'

export default function ResultsPage() {
  const settings = useSettings()
  const runNow = useRunNow()

  function handleRunNow() {
    if (window.confirm('Run the scanner now? This uses Hirebase and Claude quota and sends a digest email.')) {
      runNow.mutate()
    }
  }

  return (
    <>
      <h1>Results</h1>

      <button type="button" className="run-now" onClick={handleRunNow} disabled={runNow.isPending}>
        {runNow.isPending ? 'Running…' : 'Run now'}
      </button>

      <LastRunStatus />

      {runNow.isError && <p role="alert">Run failed: {runNow.error.message}</p>}
      {runNow.isSuccess && <p>{describeRun(runNow.data)}</p>}

      {settings.isPending && <p>Loading jobs…</p>}
      {settings.isError && <p role="alert">Couldn't load settings: {settings.error.message}</p>}
      {settings.data && <JobResults digestMinScore={settings.data.digestMinScore} />}
    </>
  )
}

function JobResults({ digestMinScore }: { digestMinScore: number }) {
  const { view, filters, filtersFor, sort, minScoreOptions, setView, setDays, setMinScore, setSearch, toggleSort, showAll } = useResultsView(digestMinScore)
  const recentJobs = useJobs(filters.days)
  const unseenJobs = useUnseenJobs()
  const savedJobs = useSavedJobs()
  const markJobsSeen = useMarkJobsSeen()
  const setJobSaved = useSetJobSaved()
  const setJobNotes = useSetJobNotes()
  const setJobApplicationStatus = useSetJobApplicationStatus()
  const [describedJob, setDescribedJob] = useState<JobResult | null>(null)
  const jobs = { all: recentJobs, unseen: unseenJobs, saved: savedJobs }[view]
  const viewJobs = jobs.data && (view === 'unseen' ? onlyUnseen(jobs.data) : jobs.data)
  const shownJobs = viewJobs ? applyJobFilters(viewJobs, filters) : []
  const shownUnseenJobIds = shownJobs.filter((job) => !job.seen).map((job) => job.id)

  function formatView(option: ResultsView): string {
    switch (option) {
      case 'all':
        return 'All'
      case 'unseen':
        return `Unseen (${unseenJobs.data ? applyJobFilters(onlyUnseen(unseenJobs.data), filtersFor('unseen')).length : '…'})`
      case 'saved':
        return `Saved (${savedJobs.data?.length ?? '…'})`
    }
  }

  return (
    <>
      <SegmentedPicker label="Results view" options={RESULTS_VIEWS} value={view} onChange={setView} formatOption={formatView} />

      <div className="results-filters">
        {view === 'all' && (
          <>
            <span className="filter-label">Found in the last</span>
            <SegmentedPicker label="Jobs found in the last" options={WINDOW_DAYS_OPTIONS} value={filters.days} onChange={setDays} formatOption={(days) => `${days}d`} />
          </>
        )}
        {view !== 'saved' && (
          <>
            <span className="filter-label">Score</span>
            <SegmentedPicker label="Minimum score" options={minScoreOptions} value={filters.minScore} onChange={setMinScore} formatOption={formatMinScore} />
          </>
        )}
        <input
          type="search"
          className="results-search"
          aria-label="Search jobs"
          placeholder="Search company, title, location"
          value={filters.search}
          onChange={(event) => setSearch(event.target.value)}
        />
      </div>

      {jobs.isPending && <p>Loading jobs…</p>}
      {jobs.isError && <p role="alert">Couldn't load jobs: {jobs.error.message}</p>}
      {viewJobs && viewJobs.length === 0 && <p>{emptyMessage(view, filters.days)}</p>}
      {viewJobs && shownJobs.length < viewJobs.length && (
        <p className="results-count">
          Showing {shownJobs.length} of {viewJobs.length} jobs ·{' '}
          <button type="button" className="link-button" onClick={showAll}>Show all</button>
        </p>
      )}
      {shownUnseenJobIds.length > 0 && (
        <button type="button" className="mark-seen" onClick={() => markJobsSeen.mutate(shownUnseenJobIds)}>
          Mark {shownUnseenJobIds.length} as seen
        </button>
      )}
      {shownJobs.length > 0 && (
        <JobsTable
          jobs={sortJobs(shownJobs, sort)}
          sort={sort}
          onSortClick={toggleSort}
          onSavedClick={(job) => setJobSaved.mutate({ job, saved: !job.saved })}
          onDescriptionClick={setDescribedJob}
          onNotesSave={(job, notes) => setJobNotes.mutate({ jobId: job.id, notes })}
          onApplicationStatusChange={(job, applicationStatus) => setJobApplicationStatus.mutate({ jobId: job.id, applicationStatus })}
        />
      )}
      {describedJob && <JobDescriptionDrawer job={describedJob} onClose={() => setDescribedJob(null)} />}
    </>
  )
}

function onlyUnseen(jobs: JobResult[]): JobResult[] {
  return jobs.filter((job) => !job.seen)
}

function emptyMessage(view: ResultsView, days: number): string {
  switch (view) {
    case 'all':
      return `No jobs in the last ${days} days.`
    case 'unseen':
      return 'No unseen jobs.'
    case 'saved':
      return 'No saved jobs yet.'
  }
}

function formatMinScore(minScore: number): string {
  return minScore === ANY_SCORE ? 'Any' : `${minScore}+`
}

function describeRun(run: RunResult): string {
  const email = run.emailSent ? `emailed ${run.emailedJobs}` : 'the email failed to send'
  return `Fetched ${run.fetched}, matched ${run.matched}, saved ${run.saved} new, scored ${run.scoring.scored}; ${email}.`
}
