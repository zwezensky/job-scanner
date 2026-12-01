import { useJobs, useRunNow } from '../api/queries.ts'
import type { RunResult } from '../api/types.ts'
import JobsTable from './JobsTable.tsx'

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

      <button type="button" onClick={handleRunNow} disabled={runNow.isPending}>
        {runNow.isPending ? 'Running...' : 'Run Now'}
      </button>

      {runNow.isError && <p role="alert">Run failed: {runNow.error.message}</p>}
      {runNow.isSuccess && <p>{describeRun(runNow.data)}</p>}

      {jobs.isPending && <p>Loading jobs…</p>}
      {jobs.isError && <p role="alert">Couldn't load jobs: {jobs.error.message}</p>}
      {jobs.data && <JobsTable jobs={jobs.data} />}
    </>
  )
}

function describeRun(run: RunResult): string {
  const email = run.emailSent ? `emailed ${run.emailedJobs}` : 'the email failed to send'
  return `Fetched ${run.fetched}, matched ${run.matched}, saved ${run.saved} new, scored ${run.scoring.scored}; ${email}.`
}
