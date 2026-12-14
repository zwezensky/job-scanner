import { useSearchParams } from 'react-router'
import { DEFAULT_SORT_COLUMN, DEFAULT_SORT_DIRECTIONS, type JobSort, type SortColumn, type SortDirection } from '../jobs/sortJobs.ts'

export const WINDOW_DAYS_OPTIONS = [3, 7, 30] as const
export type WindowDays = (typeof WINDOW_DAYS_OPTIONS)[number]

const DEFAULT_WINDOW_DAYS: WindowDays = 7

export const RESULTS_VIEWS = ['all', 'unseen', 'saved'] as const
export type ResultsView = (typeof RESULTS_VIEWS)[number]

const DEFAULT_RESULTS_VIEW: ResultsView = 'all'

export const ANY_SCORE = 0
const MIN_SCORE_PRESETS = [ANY_SCORE, 50, 70, 85]

type ViewParam = 'view' | 'days' | 'minScore' | 'search' | 'sort' | 'direction'

export interface JobFilters {
  days: WindowDays
  minScore: number
  search: string
}

export function useResultsView(defaultMinScore: number) {
  const [searchParams, setSearchParams] = useSearchParams()

  const view = parseResultsView(searchParams.get('view'))

  const minScore = parseMinScore(searchParams.get('minScore')) ?? defaultMinScore

  function filtersFor(view: ResultsView): JobFilters {
    return {
      days: parseWindowDays(searchParams.get('days')),
      minScore: view === 'saved' ? ANY_SCORE : minScore,
      search: searchParams.get('search') ?? '',
    }
  }

  const filters = filtersFor(view)

  const sortColumn = parseSortColumn(searchParams.get('sort'))
  const sort: JobSort = {
    column: sortColumn,
    direction: parseSortDirection(searchParams.get('direction')) ?? DEFAULT_SORT_DIRECTIONS[sortColumn],
  }

  const minScoreOptions = [...new Set([...MIN_SCORE_PRESETS, defaultMinScore])].toSorted((a, b) => a - b)

  const paramDefaults: Record<ViewParam, string> = {
    view: DEFAULT_RESULTS_VIEW,
    days: String(DEFAULT_WINDOW_DAYS),
    minScore: String(defaultMinScore),
    search: '',
    sort: DEFAULT_SORT_COLUMN,
    direction: '',
  }

  function updateParams(updates: Partial<Record<ViewParam, string>>) {
    setSearchParams(
      (params) => {
        for (const [name, value] of Object.entries(updates)) {
          if (value === paramDefaults[name as ViewParam]) {
            params.delete(name)
          } else {
            params.set(name, value)
          }
        }
        return params
      },
      { replace: true },
    )
  }

  function setView(view: ResultsView) {
    updateParams({ view })
  }

  function setDays(days: WindowDays) {
    updateParams({ days: String(days) })
  }

  function setMinScore(minScore: number) {
    updateParams({ minScore: String(minScore) })
  }

  function setSearch(search: string) {
    updateParams({ search })
  }

  function toggleSort(column: SortColumn) {
    const direction = column === sort.column ? oppositeDirection(sort.direction) : DEFAULT_SORT_DIRECTIONS[column]
    updateParams({ sort: column, direction: direction === DEFAULT_SORT_DIRECTIONS[column] ? '' : direction })
  }

  function showAll() {
    updateParams(view === 'saved' ? { search: '' } : { minScore: String(ANY_SCORE), search: '' })
  }

  return { view, filters, filtersFor, sort, minScoreOptions, setView, setDays, setMinScore, setSearch, toggleSort, showAll }
}

function parseResultsView(value: string | null): ResultsView {
  return RESULTS_VIEWS.find((view) => view === value) ?? DEFAULT_RESULTS_VIEW
}

function parseWindowDays(value: string | null): WindowDays {
  return WINDOW_DAYS_OPTIONS.find((option) => String(option) === value) ?? DEFAULT_WINDOW_DAYS
}

function parseMinScore(value: string | null): number | null {
  if (value === null || !/^\d{1,3}$/.test(value)) {
    return null
  }
  const minScore = Number(value)
  return minScore <= 100 ? minScore : null
}

function parseSortColumn(value: string | null): SortColumn {
  return value === 'score' || value === 'posted' || value === 'company' ? value : DEFAULT_SORT_COLUMN
}

function parseSortDirection(value: string | null): SortDirection | null {
  return value === 'asc' || value === 'desc' ? value : null
}

function oppositeDirection(direction: SortDirection): SortDirection {
  return direction === 'asc' ? 'desc' : 'asc'
}
