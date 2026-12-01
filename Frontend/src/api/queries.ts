import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { getJobs, runNow } from './api.ts'

const JOBS_KEY = ['jobs'] as const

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
