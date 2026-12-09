import type { components } from './schema'

export type HealthResponse = components['schemas']['HealthResponse']
export type MeResponse = components['schemas']['MeResponse']
export type Role = MeResponse['roles'][number]
export type Hero = components['schemas']['HeroResponse']
export type HeroRole = Hero['roleType']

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

/** The backend sets a JS-readable XSRF-TOKEN cookie; state-changing requests must echo it in a header. */
function xsrfToken(): string | undefined {
  const match = document.cookie.split('; ').find((c) => c.startsWith('XSRF-TOKEN='))
  return match ? decodeURIComponent(match.slice('XSRF-TOKEN='.length)) : undefined
}

const SAFE_METHODS = new Set(['GET', 'HEAD', 'OPTIONS'])

export async function apiFetch<T>(path: string, init?: RequestInit): Promise<T> {
  const headers = new Headers(init?.headers)
  if (!headers.has('Accept')) headers.set('Accept', 'application/json')
  if (!SAFE_METHODS.has((init?.method ?? 'GET').toUpperCase())) {
    const token = xsrfToken()
    if (token) headers.set('X-XSRF-TOKEN', token)
  }
  const res = await fetch(`${BASE_URL}${path}`, { credentials: 'include', ...init, headers })
  if (!res.ok) {
    const problem = await res.json().catch(() => undefined)
    throw new ApiError(res.status, problem)
  }
  if (res.status === 204) return undefined as T
  return (await res.json()) as T
}

export const getHealth = () => apiFetch<HealthResponse>('/api/health')

/** The signed-in user, or null when anonymous (401 is an answer here, not an error). */
export async function getMe(): Promise<MeResponse | null> {
  try {
    return await apiFetch<MeResponse>('/api/me')
  } catch (err) {
    if (err instanceof ApiError && err.status === 401) return null
    throw err
  }
}

export const logout = () => apiFetch<void>('/api/auth/logout', { method: 'POST' })

/** Active heroes, sorted by name. Public and HTTP-cached by the backend (ETag + max-age). */
export const getHeroes = () => apiFetch<Hero[]>('/api/heroes')
