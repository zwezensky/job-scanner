import type { JobResult } from '../api/types.ts'
import { ANY_SCORE, type JobFilters } from '../hooks/useJobFilters.ts'

export function applyJobFilters(jobs: JobResult[], filters: JobFilters): JobResult[] {
  return jobs.filter((job) => meetsMinScore(job, filters.minScore))
}

function meetsMinScore(job: JobResult, minScore: number): boolean {
  return minScore === ANY_SCORE || (job.score !== null && job.score >= minScore)
}
