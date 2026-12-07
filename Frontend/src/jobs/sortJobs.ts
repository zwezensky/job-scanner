import type { JobResult } from '../api/types.ts'

export type SortColumn = 'score' | 'posted' | 'company'
export type SortDirection = 'asc' | 'desc'

export interface JobSort {
  column: SortColumn
  direction: SortDirection
}

export const DEFAULT_SORT_COLUMN: SortColumn = 'score'

// The direction a column starts in when first clicked: best score, newest posting, A to Z.
export const DEFAULT_SORT_DIRECTIONS: Record<SortColumn, SortDirection> = {
  score: 'desc',
  posted: 'desc',
  company: 'asc',
}

// Empty values go last in both directions. Ties keep the incoming order, which from the API is newest found first.
export function sortJobs(jobs: JobResult[], sort: JobSort): JobResult[] {
  switch (sort.column) {
    case 'score':
      return jobs.toSorted((a, b) => compareEmptyLast(a.score, b.score, sort.direction, (x, y) => x - y))
    case 'posted':
      return jobs.toSorted((a, b) => compareEmptyLast(a.postedAt, b.postedAt, sort.direction, (x, y) => Date.parse(x) - Date.parse(y)))
    case 'company':
      return jobs.toSorted((a, b) => compareEmptyLast(a.company, b.company, sort.direction, (x, y) => x.localeCompare(y, undefined, { sensitivity: 'base' })))
  }
}

function compareEmptyLast<T>(a: T | null, b: T | null, direction: SortDirection, compare: (x: T, y: T) => number): number {
  if (a === null || b === null) {
    return Number(a === null) - Number(b === null)
  }
  return direction === 'asc' ? compare(a, b) : compare(b, a)
}
