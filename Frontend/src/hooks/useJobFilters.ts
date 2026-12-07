import { useSearchParams } from 'react-router'

export const WINDOW_DAYS_OPTIONS = [3, 7, 30] as const
export type WindowDays = (typeof WINDOW_DAYS_OPTIONS)[number]

const DEFAULT_WINDOW_DAYS: WindowDays = 7

export const ANY_SCORE = 0
const MIN_SCORE_PRESETS = [ANY_SCORE, 50, 70, 85]

export interface JobFilters {
  days: WindowDays
  minScore: number
}

export function useJobFilters(defaultMinScore: number) {
  const [searchParams, setSearchParams] = useSearchParams()

  const filters: JobFilters = {
    days: parseWindowDays(searchParams.get('days')),
    minScore: parseMinScore(searchParams.get('minScore')) ?? defaultMinScore,
  }

  const minScoreOptions = [...new Set([...MIN_SCORE_PRESETS, defaultMinScore])].toSorted((a, b) => a - b)

  function setParam(name: string, value: number, defaultValue: number) {
    setSearchParams(
      (params) => {
        if (value === defaultValue) {
          params.delete(name)
        } else {
          params.set(name, String(value))
        }
        return params
      },
      // Filter clicks shouldn't fill up the Back button history.
      { replace: true },
    )
  }

  function setDays(days: WindowDays) {
    setParam('days', days, DEFAULT_WINDOW_DAYS)
  }

  function setMinScore(minScore: number) {
    setParam('minScore', minScore, defaultMinScore)
  }

  function showAll() {
    setMinScore(ANY_SCORE)
  }

  return { filters, minScoreOptions, setDays, setMinScore, showAll }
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
