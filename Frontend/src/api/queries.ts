import { keepPreviousData, type QueryClient, type QueryKey, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { addWatchlistCompany, deleteWatchlistCompany, getJobDescription, getJobs, getLatestRun, getProfile, getSavedJobs, getSettings, getUnseenJobs, getWatchlist, markJobsSeen, runNow, saveProfile, saveSettings, setJobApplicationStatus, setJobNotes, setJobSaved } from './api.ts'
import type { ApplicationStatus, JobResult } from './types.ts'

const JOBS_KEY = ['jobs'] as const
const SAVED_JOBS_KEY = [...JOBS_KEY, 'saved'] as const
const UNSEEN_JOBS_KEY = [...JOBS_KEY, 'unseen'] as const
const JOB_DESCRIPTION_KEY = ['job-description'] as const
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

export function useUnseenJobs() {
  return useQuery({
    queryKey: UNSEEN_JOBS_KEY,
    queryFn: getUnseenJobs,
  })
}

export function useJobDescription(jobId: number) {
  return useQuery({
    queryKey: [...JOB_DESCRIPTION_KEY, jobId],
    queryFn: () => getJobDescription(jobId),
    staleTime: Infinity,
  })
}

export function useMarkJobsSeen() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (jobIds: number[]) => markJobsSeen(jobIds),
    onMutate: async (jobIds) => ({ previousLists: await patchCachedJobs(queryClient, jobIds, { seen: true }) }),
    onError: (_error, _variables, context) => restoreJobLists(queryClient, context?.previousLists),
  })
}

export function useSetJobSaved() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({ job, saved }: { job: JobResult; saved: boolean }) => setJobSaved(job.id, saved),
    onMutate: async ({ job, saved }) => {
      const changes = { saved, ...seenWhen(saved) }
      const previousLists = await patchCachedJobs(queryClient, [job.id], changes)
      queryClient.setQueryData<JobResult[]>(SAVED_JOBS_KEY, (savedJobs) => {
        if (!savedJobs) {
          return savedJobs
        }
        const otherJobs = savedJobs.filter((savedJob) => savedJob.id !== job.id)
        return saved ? [{ ...job, ...changes }, ...otherJobs] : otherJobs
      })
      return { previousLists }
    },
    onError: (_error, _variables, context) => restoreJobLists(queryClient, context?.previousLists),
  })
}

export function useSetJobNotes() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({ jobId, notes }: { jobId: number; notes: string | null }) => setJobNotes(jobId, notes),
    onMutate: async ({ jobId, notes }) => ({ previousLists: await patchCachedJobs(queryClient, [jobId], { notes, ...seenWhen(notes !== null) }) }),
    onError: (_error, _variables, context) => restoreJobLists(queryClient, context?.previousLists),
  })
}

// The dropdown changes right away; appliedAt comes from the server's reply, since the server sets it.
export function useSetJobApplicationStatus() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({ jobId, applicationStatus }: { jobId: number; applicationStatus: ApplicationStatus | null }) =>
      setJobApplicationStatus(jobId, applicationStatus),
    onMutate: async ({ jobId, applicationStatus }) => ({ previousLists: await patchCachedJobs(queryClient, [jobId], { applicationStatus, ...seenWhen(applicationStatus !== null) }) }),
    onSuccess: (updatedJob) => patchCachedJobs(queryClient, [updatedJob.id], { appliedAt: updatedJob.appliedAt }),
    onError: (_error, _variables, context) => restoreJobLists(queryClient, context?.previousLists),
  })
}

type CachedJobLists = [QueryKey, JobResult[] | undefined][]

// Changes jobs in every cached job list (each date window, Saved, and Unseen) right away, instead of refetching.
// Returns the lists as they were, so a failed call can put them back.
async function patchCachedJobs(queryClient: QueryClient, jobIds: number[], changes: Partial<JobResult>): Promise<CachedJobLists> {
  await queryClient.cancelQueries({ queryKey: JOBS_KEY })
  const previousLists = queryClient.getQueriesData<JobResult[]>({ queryKey: JOBS_KEY })
  queryClient.setQueriesData<JobResult[]>({ queryKey: JOBS_KEY }, (jobs) =>
    jobs?.map((cachedJob) => (jobIds.includes(cachedJob.id) ? { ...cachedJob, ...changes } : cachedJob)),
  )
  return previousLists
}

function seenWhen(touched: boolean): Partial<JobResult> {
  return touched ? { seen: true } : {}
}

function restoreJobLists(queryClient: QueryClient, previousLists: CachedJobLists | undefined) {
  previousLists?.forEach(([queryKey, jobs]) => queryClient.setQueryData(queryKey, jobs))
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
