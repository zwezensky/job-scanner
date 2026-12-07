import { useSearchParams } from 'react-router'

export const WINDOW_DAYS_OPTIONS = [3, 7, 30] as const
export type WindowDays = (typeof WINDOW_DAYS_OPTIONS)[number]

const DEFAULT_WINDOW_DAYS: WindowDays = 7

export const ANY_SCORE = 0
const MIN_SCORE_PRESETS = [ANY_SCORE, 50, 70, 85]

type FilterParam = 'days' | 'minScore' | 'search'

export interface JobFilters {
  days: WindowDays
  minScore: number
  search: string
}

export function useJobFilters(defaultMinScore: number) {
  const [searchParams, setSearchParams] = useSearchParams()

  const filters: JobFilters = {
    days: parseWindowDays(searchParams.get('days')),
    minScore: parseMinScore(searchParams.get('minScore')) ?? defaultMinScore,
    search: searchParams.get('search') ?? '',
  }

  const minScoreOptions = [...new Set([...MIN_SCORE_PRESETS, defaultMinScore])].toSorted((a, b) => a - b)

  const paramDefaults: Record<FilterParam, string> = {
    days: String(DEFAULT_WINDOW_DAYS),
    minScore: String(defaultMinScore),
    search: '',
  }

  // One setSearchParams call per change, since a second call in the same click would overwrite the first.
  function updateParams(updates: Partial<Record<FilterParam, string>>) {
    setSearchParams(
      (params) => {
        for (const [name, value] of Object.entries(updates)) {
          if (value === paramDefaults[name as FilterParam]) {
            params.delete(name)
          } else {
            params.set(name, value)
          }
        }
        return params
      },
      // Filter clicks shouldn't fill up the Back button history.
      { replace: true },
    )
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

  function showAll() {
    updateParams({ minScore: String(ANY_SCORE), search: '' })
  }

  return { filters, minScoreOptions, setDays, setMinScore, setSearch, showAll }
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
