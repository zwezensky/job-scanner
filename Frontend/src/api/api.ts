import { getJson, request, requestOrNullIfNoContent, sendJson } from './client.ts'
import type { ApplicationStatus, JobResult, NewWatchlistCompany, PipelineRun, RunResult, Settings, WatchlistCompany } from './types.ts'

export function getJobs(days: number): Promise<JobResult[]> {
  return getJson(`/api/jobs?days=${days}`)
}

export function getSavedJobs(): Promise<JobResult[]> {
  return getJson('/api/jobs/saved')
}

export function getUnseenJobs(): Promise<JobResult[]> {
  return getJson('/api/jobs/unseen')
}

export async function getJobDescription(id: number): Promise<string | null> {
  const response = await requestOrNullIfNoContent(`/api/jobs/${id}/description`)
  return response ? await response.text() : null
}

export async function markJobsSeen(ids: number[]): Promise<void> {
  await request('/api/jobs/seen', {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ids }),
  })
}

export async function setJobSaved(id: number, saved: boolean): Promise<void> {
  await request(`/api/jobs/${id}/saved`, { method: saved ? 'PUT' : 'DELETE' })
}

export async function setJobNotes(id: number, notes: string | null): Promise<void> {
  await request(`/api/jobs/${id}/notes`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ notes }),
  })
}

export function setJobApplicationStatus(id: number, status: ApplicationStatus | null): Promise<JobResult> {
  return sendJson('PUT', `/api/jobs/${id}/application-status`, { status })
}

export function runNow(): Promise<RunResult> {
  return sendJson('POST', '/api/runs')
}

export async function getLatestRun(): Promise<PipelineRun | null> {
  const response = await requestOrNullIfNoContent('/api/runs/latest')
  return response ? ((await response.json()) as PipelineRun) : null
}

export function getWatchlist(): Promise<WatchlistCompany[]> {
  return getJson('/api/watchlist')
}

export function addWatchlistCompany(company: NewWatchlistCompany): Promise<WatchlistCompany> {
  return sendJson('POST', '/api/watchlist', company)
}

export async function deleteWatchlistCompany(id: number): Promise<void> {
  await request(`/api/watchlist/${id}`, { method: 'DELETE' })
}

export function getSettings(): Promise<Settings> {
  return getJson('/api/settings')
}

export function saveSettings(settings: Settings): Promise<Settings> {
  return sendJson('PUT', '/api/settings', settings)
}

// The profile is plain text, not JSON.
export async function getProfile(): Promise<string> {
  const response = await requestOrNullIfNoContent('/api/profile')
  return response ? await response.text() : ''
}

export async function saveProfile(profileText: string): Promise<void> {
  await request('/api/profile', {
    method: 'PUT',
    headers: { 'Content-Type': 'text/plain' },
    body: profileText,
  })
}
