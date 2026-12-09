import type { components } from './schema'

export type HealthResponse = components['schemas']['HealthResponse']

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? ''

/** RFC 7807 problem details as returned by the backend. */
export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
}

export class ApiError extends Error {
  readonly status: number
  readonly problem?: ProblemDetail

  constructor(status: number, problem?: ProblemDetail) {
    super(problem?.detail ?? problem?.title ?? `Request failed (${status})`)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }
}

export async function apiFetch<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${BASE_URL}${path}`, {
    credentials: 'include',
    ...init,
    headers: { Accept: 'application/json', ...init?.headers },
  })
  if (!res.ok) {
    const problem = await res.json().catch(() => undefined)
    throw new ApiError(res.status, problem)
  }
  return (await res.json()) as T
}

export const getHealth = () => apiFetch<HealthResponse>('/api/health')
