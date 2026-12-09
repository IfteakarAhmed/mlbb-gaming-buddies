import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import { createMemoryRouter, RouterProvider, type RouteObject } from 'react-router'
import { vi } from 'vitest'
import type { MeResponse } from '@/api/client'

export const player: MeResponse = { id: 1, email: 'p@example.com', name: 'Pat Player', roles: ['PLAYER'] }
export const admin: MeResponse = { id: 2, email: 'a@example.com', name: 'Ada Admin', roles: ['PLAYER', 'ADMIN'] }

/** Stubs fetch: /api/me answers with `me` (200) or 401 when null; everything else uses `others`. */
export function stubApi(me: MeResponse | null | 'error', others: Record<string, () => Response> = {}) {
  const fetchMock = vi.fn((input: RequestInfo | URL, _init?: RequestInit) => {
    const url = String(input)
    if (url.endsWith('/api/me')) {
      if (me === 'error') return Promise.resolve(Response.json({ status: 500, detail: 'boom' }, { status: 500 }))
      return Promise.resolve(
        me ? Response.json(me) : Response.json({ status: 401, detail: 'Authentication required' }, { status: 401 }),
      )
    }
    const handler = others[url]
    return Promise.resolve(handler ? handler() : new Response(null, { status: 404 }))
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

export function renderRoutes(routes: RouteObject[], initialEntry: string) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  const router = createMemoryRouter(routes, { initialEntries: [initialEntry] })
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  )
  return { router, client }
}
