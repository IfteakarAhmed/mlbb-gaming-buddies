import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError, apiFetch, getMe, logout } from './client'

afterEach(() => {
  vi.unstubAllGlobals()
  document.cookie = 'XSRF-TOKEN=; Max-Age=0; path=/'
})

describe('apiFetch', () => {
  it('sends the XSRF token on state-changing requests only', async () => {
    document.cookie = 'XSRF-TOKEN=abc123; path=/'
    const fetchMock = vi.fn().mockResolvedValue(new Response(null, { status: 204 }))
    vi.stubGlobal('fetch', fetchMock)

    await logout()
    await apiFetch('/api/health')

    const post = fetchMock.mock.calls[0][1] as RequestInit
    const get = fetchMock.mock.calls[1][1] as RequestInit
    expect(post.method).toBe('POST')
    expect((post.headers as Headers).get('X-XSRF-TOKEN')).toBe('abc123')
    expect(post.credentials).toBe('include')
    expect((get.headers as Headers).has('X-XSRF-TOKEN')).toBe(false)
  })

  it('returns undefined for 204 and throws ApiError with the problem detail otherwise', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(new Response(null, { status: 204 })))
    await expect(apiFetch('/x', { method: 'POST' })).resolves.toBeUndefined()

    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(Response.json({ status: 403, detail: 'Access denied' }, { status: 403 })),
    )
    await expect(apiFetch('/x')).rejects.toMatchObject({ status: 403, message: 'Access denied' })
  })
})

describe('getMe', () => {
  it('maps 401 to null and rethrows other failures', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ status: 401 }, { status: 401 })))
    await expect(getMe()).resolves.toBeNull()

    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ status: 500 }, { status: 500 })))
    await expect(getMe()).rejects.toBeInstanceOf(ApiError)
  })
})
