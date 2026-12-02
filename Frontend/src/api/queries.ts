import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { addWatchlistCompany, deleteWatchlistCompany, getJobs, getWatchlist, runNow } from './api.ts'

const JOBS_KEY = ['jobs'] as const
const WATCHLIST_KEY = ['watchlist'] as const

export function useJobs() {
  return useQuery({
    queryKey: JOBS_KEY,
    queryFn: getJobs,
  })
}

export function useRunNow() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: runNow,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: JOBS_KEY }),
  })
}

export function useWatchlist() {
  return useQuery({
    queryKey: WATCHLIST_KEY,
    queryFn: getWatchlist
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
