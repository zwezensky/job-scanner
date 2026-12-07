import type { JobResult } from '../api/types.ts'
import { ANY_SCORE, type JobFilters } from '../hooks/useResultsView.ts'

export function applyJobFilters(jobs: JobResult[], filters: JobFilters): JobResult[] {
  const searchTerms = filters.search.toLowerCase().split(/\s+/).filter((term) => term !== '')
  return jobs.filter((job) => meetsMinScore(job, filters.minScore) && matchesSearch(job, searchTerms))
}

function meetsMinScore(job: JobResult, minScore: number): boolean {
  return minScore === ANY_SCORE || (job.score !== null && job.score >= minScore)
}

function matchesSearch(job: JobResult, searchTerms: string[]): boolean {
  const searchableText = [job.company, job.title, job.location ?? ''].join(' ').toLowerCase()
  return searchTerms.every((term) => searchableText.includes(term))
}
