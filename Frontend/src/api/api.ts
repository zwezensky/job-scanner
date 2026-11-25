import { ApiError, getJson, request, sendJson } from './client.ts'
import type { JobResult, NewWatchlistCompany, RunResult, Settings, WatchlistCompany } from './types.ts'

export function getJobs(): Promise<JobResult[]> {
  return getJson('/api/jobs')
}

export function runNow(): Promise<RunResult> {
  return sendJson('POST', '/api/runs')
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

// The profile is plain text, not JSON. The backend answers 404 until one is saved.
export async function getProfile(): Promise<string> {
  try {
    const response = await request('/api/profile')
    return await response.text()
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      return ''
    }
    throw error
  }
}

export async function saveProfile(profileText: string): Promise<void> {
  await request('/api/profile', {
    method: 'PUT',
    headers: { 'Content-Type': 'text/plain' },
    body: profileText,
  })
}
