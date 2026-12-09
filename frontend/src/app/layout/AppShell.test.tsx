import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { admin, player, renderRoutes, stubApi } from '@/features/auth/testUtils'
import { AppShell } from './AppShell'

afterEach(() => {
  vi.unstubAllGlobals()
  document.cookie = 'XSRF-TOKEN=; Max-Age=0; path=/'
})

const routes = [{ element: <AppShell />, children: [{ path: '/', element: <p>home</p> }] }]

describe('AppShell auth header', () => {
  it('shows Log in when signed out', async () => {
    stubApi(null)
    renderRoutes(routes, '/')
    expect(await screen.findByRole('link', { name: 'Log in' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Log out' })).not.toBeInTheDocument()
  })

  it('shows name and Log out for a player, without the Admin link', async () => {
    stubApi(player)
    renderRoutes(routes, '/')
    expect(await screen.findByRole('link', { name: 'Pat Player' })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Admin' })).not.toBeInTheDocument()
  })

  it('shows the Admin link for admins', async () => {
    stubApi(admin)
    renderRoutes(routes, '/')
    expect(await screen.findByRole('link', { name: 'Admin' })).toBeInTheDocument()
  })

  it('logs out with the XSRF header and returns to the signed-out state', async () => {
    document.cookie = 'XSRF-TOKEN=tok42; path=/'
    const fetchMock = stubApi(player, { '/api/auth/logout': () => new Response(null, { status: 204 }) })
    renderRoutes(routes, '/')
    await userEvent.click(await screen.findByRole('button', { name: 'Log out' }))

    expect(await screen.findByRole('link', { name: 'Log in' })).toBeInTheDocument()
    const call = fetchMock.mock.calls.find(([url]) => String(url) === '/api/auth/logout')!
    expect(((call[1] as RequestInit).headers as Headers).get('X-XSRF-TOKEN')).toBe('tok42')
    await waitFor(() => expect(screen.queryByRole('button', { name: 'Log out' })).not.toBeInTheDocument())
  })
})
