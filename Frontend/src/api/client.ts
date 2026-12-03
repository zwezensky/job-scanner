export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

export async function request(path: string, init?: RequestInit): Promise<Response> {
  const response = await fetch(path, init)
  if (!response.ok) {
    throw new ApiError(response.status, await errorMessage(response))
  }
  return response
}

// Endpoints answer 204 No Content when there is nothing yet. That is a success, not an error.
export async function requestOrNullIfNoContent(path: string): Promise<Response | null> {
  const response = await request(path)
  return response.status === 204 ? null : response
}

export async function getJson<T>(path: string): Promise<T> {
  const response = await request(path)
  return (await response.json()) as T
}

export async function sendJson<T>(method: 'POST' | 'PUT', path: string, body?: unknown): Promise<T> {
  const response = await request(path, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  return (await response.json()) as T
}

async function errorMessage(response: Response): Promise<string> {
  const fallback = `${response.status} ${response.statusText}`.trim()
  if (!response.headers.get('Content-Type')?.includes('json')) {
    return fallback
  }
  const problem = (await response.json()) as { detail?: string; title?: string }
  return problem.detail ?? problem.title ?? fallback
}
