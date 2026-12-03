import { useLatestRun } from '../api/queries.ts'
import type { PipelineRun } from '../api/types.ts'

export default function LastRunStatus() {
  const latestRun = useLatestRun()

  if (latestRun.isPending) {
    return null
  }
  if (latestRun.isError) {
    return <p role="alert">Couldn't load the last run: {latestRun.error.message}</p>
  }
  return <p>{describeLastRun(latestRun.data)}</p>
}

function describeLastRun(run: PipelineRun | null): string {
  if (run === null) {
    return 'No runs yet.'
  }
  const finishedAt = new Date(run.finishedAt).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' })
  const trigger = run.triggeredBy === 'SCHEDULED' ? 'scheduled' : 'Run now'
  const email = run.emailSent
    ? `emailed ${run.emailedJobs} ${run.emailedJobs === 1 ? 'job' : 'jobs'}`
    : 'email failed, will retry next run'
  return `Last ran ${finishedAt} (${trigger}), ${email}.`
}
