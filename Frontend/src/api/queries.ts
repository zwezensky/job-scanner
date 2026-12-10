import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { addWatchlistCompany, deleteWatchlistCompany, getJobs, getLatestRun, getProfile, getSavedJobs, getSettings, getWatchlist, runNow, saveProfile, saveSettings, setJobSaved } from './api.ts'
import type { JobResult } from './types.ts'

const JOBS_KEY = ['jobs'] as const
const SAVED_JOBS_KEY = [...JOBS_KEY, 'saved'] as const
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

export function useSavedJobs() {
  return useQuery({
    queryKey: SAVED_JOBS_KEY,
    queryFn: getSavedJobs,
  })
}

export function useSetJobSaved() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({ job, saved }: { job: JobResult; saved: boolean }) => setJobSaved(job.id, saved),
    onMutate: async ({ job, saved }) => {
      await queryClient.cancelQueries({ queryKey: JOBS_KEY })
      const previousLists = queryClient.getQueriesData<JobResult[]>({ queryKey: JOBS_KEY })

      queryClient.setQueriesData<JobResult[]>({ queryKey: JOBS_KEY }, (jobs) =>
        jobs?.map((cachedJob) => (cachedJob.id === job.id ? { ...cachedJob, saved } : cachedJob)),
      )
      queryClient.setQueryData<JobResult[]>(SAVED_JOBS_KEY, (savedJobs) => {
        if (!savedJobs) {
          return savedJobs
        }
        const otherJobs = savedJobs.filter((savedJob) => savedJob.id !== job.id)
        return saved ? [{ ...job, saved }, ...otherJobs] : otherJobs
      })

      return { previousLists }
    },
    onError: (_error, _variables, context) => {
      context?.previousLists.forEach(([queryKey, jobs]) => queryClient.setQueryData(queryKey, jobs))
    },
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
