import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { addWatchlistCompany, deleteWatchlistCompany, getJobs, getLatestRun, getProfile, getSettings, getWatchlist, runNow, saveProfile, saveSettings } from './api.ts'

const JOBS_KEY = ['jobs'] as const
const LATEST_RUN_KEY = ['runs', 'latest'] as const
const WATCHLIST_KEY = ['watchlist'] as const
const PROFILE_KEY = ['profile'] as const
const SETTINGS_KEY = ['settings'] as const

export function useJobs(days: number) {
  return useQuery({
    queryKey: [...JOBS_KEY, days],
    queryFn: () => getJobs(days),
    placeholderData: keepPreviousData,
  })
}

export function useRunNow() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: runNow,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: JOBS_KEY })
      queryClient.invalidateQueries({ queryKey: LATEST_RUN_KEY })
    },
  })
}

export function useLatestRun() {
  return useQuery({
    queryKey: LATEST_RUN_KEY,
    queryFn: getLatestRun,
  })
}

export function useWatchlist() {
  return useQuery({
    queryKey: WATCHLIST_KEY,
    queryFn: getWatchlist,
  })
}

export function useAddWatchlistCompany() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: addWatchlistCompany,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: WATCHLIST_KEY }),
  })
}

export function useDeleteWatchlistCompany() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: deleteWatchlistCompany,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: WATCHLIST_KEY }),
  })
}

export function useProfile() {
  return useQuery({
    queryKey: PROFILE_KEY,
    queryFn: getProfile,
  })
}

export function useSaveProfile() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: saveProfile,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: PROFILE_KEY }),
  })
}

export function useSettings() {
  return useQuery({
    queryKey: SETTINGS_KEY,
    queryFn: getSettings,
  })
}

export function useSaveSettings() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: saveSettings,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SETTINGS_KEY }),
  })
}
