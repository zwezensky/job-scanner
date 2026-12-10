import { useJobs, useRunNow, useSavedJobs, useSetJobApplicationStatus, useSetJobNotes, useSetJobSaved, useSettings } from '../api/queries.ts'
import type { RunResult } from '../api/types.ts'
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
  const { view, filters, sort, minScoreOptions, setView, setDays, setMinScore, setSearch, toggleSort, showAll } = useResultsView(digestMinScore)
  const recentJobs = useJobs(filters.days)
  const savedJobs = useSavedJobs()
  const setJobSaved = useSetJobSaved()
  const setJobNotes = useSetJobNotes()
  const setJobApplicationStatus = useSetJobApplicationStatus()
  const jobs = view === 'saved' ? savedJobs : recentJobs
  const shownJobs = jobs.data ? applyJobFilters(jobs.data, filters) : []

  function formatView(option: ResultsView): string {
    return option === 'saved' ? `Saved (${savedJobs.data?.length ?? '…'})` : 'All'
  }

  return (
    <>
      <SegmentedPicker label="Results view" options={RESULTS_VIEWS} value={view} onChange={setView} formatOption={formatView} />

      <div className="results-filters">
        {view === 'all' && (
          <>
            <span className="filter-label">Found in the last</span>
            <SegmentedPicker label="Jobs found in the last" options={WINDOW_DAYS_OPTIONS} value={filters.days} onChange={setDays} formatOption={(days) => `${days}d`} />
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
      {jobs.data && jobs.data.length === 0 && <p>{view === 'saved' ? 'No saved jobs yet.' : `No jobs in the last ${filters.days} days.`}</p>}
      {jobs.data && shownJobs.length < jobs.data.length && (
        <p className="results-count">
          Showing {shownJobs.length} of {jobs.data.length} jobs ·{' '}
          <button type="button" className="link-button" onClick={showAll}>Show all</button>
        </p>
      )}
      {shownJobs.length > 0 && (
        <JobsTable
          jobs={sortJobs(shownJobs, sort)}
          sort={sort}
          onSortClick={toggleSort}
          onSavedClick={(job) => setJobSaved.mutate({ job, saved: !job.saved })}
          onNotesSave={(job, notes) => setJobNotes.mutate({ jobId: job.id, notes })}
          onApplicationStatusChange={(job, applicationStatus) => setJobApplicationStatus.mutate({ jobId: job.id, applicationStatus })}
        />
      )}
    </>
  )
}

function formatMinScore(minScore: number): string {
  return minScore === ANY_SCORE ? 'Any' : `${minScore}+`
}

function describeRun(run: RunResult): string {
  const email = run.emailSent ? `emailed ${run.emailedJobs}` : 'the email failed to send'
  return `Fetched ${run.fetched}, matched ${run.matched}, saved ${run.saved} new, scored ${run.scoring.scored}; ${email}.`
}
