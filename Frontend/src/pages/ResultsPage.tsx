import { useJobs, useRunNow } from '../api/queries.ts'
import type { JobResult, RunResult } from '../api/types.ts'
import JobsTable from '../components/JobsTable.tsx'
import LastRunStatus from '../components/LastRunStatus.tsx'

export default function ResultsPage() {
  const jobs = useJobs()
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

      {jobs.isPending && <p>Loading jobs…</p>}
      {jobs.isError && <p role="alert">Couldn't load jobs: {jobs.error.message}</p>}
      {jobs.data && jobs.data.length === 0 && <p>No jobs in the last 30 days.</p>}
      {jobs.data && jobs.data.length > 0 && <JobsTable jobs={orderJobsByScore(jobs.data)} />}
    </>
  )
}

// Best score first, with unscored jobs last. Ties stay newest first, the order the API sends.
function orderJobsByScore(jobs: JobResult[]): JobResult[] {
  return jobs.toSorted((a, b) => (b.score ?? -1) - (a.score ?? -1))
}

function describeRun(run: RunResult): string {
  const email = run.emailSent ? `emailed ${run.emailedJobs}` : 'the email failed to send'
  return `Fetched ${run.fetched}, matched ${run.matched}, saved ${run.saved} new, scored ${run.scoring.scored}; ${email}.`
}
