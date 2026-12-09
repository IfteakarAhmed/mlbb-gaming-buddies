import { screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { RequireAuth } from './RequireAuth'
import { RequireRole } from './RequireRole'
import { admin, player, renderRoutes, stubApi } from './testUtils'

afterEach(() => vi.unstubAllGlobals())

const routes = [
  { path: '/login', element: <p>login page</p> },
  {
    element: <RequireAuth />,
    children: [
      { path: '/account', element: <p>account page</p> },
      { element: <RequireRole role="ADMIN" />, children: [{ path: '/admin', element: <p>admin page</p> }] },
    ],
  },
]

describe('RequireAuth', () => {
  it('shows loading first, then redirects anonymous users to login with returnTo', async () => {
    stubApi(null)
    const { router } = renderRoutes(routes, '/account?tab=1')
    expect(screen.getByText(/loading/i)).toBeInTheDocument()
    expect(await screen.findByText('login page')).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/login')
    expect(router.state.location.search).toBe('?returnTo=%2Faccount%3Ftab%3D1')
  })

  it('renders the page for a signed-in user', async () => {
    stubApi(player)
    renderRoutes(routes, '/account')
    expect(await screen.findByText('account page')).toBeInTheDocument()
  })

  it('shows an error state with retry when the session check fails', async () => {
    stubApi('error')
    renderRoutes(routes, '/account')
    expect(await screen.findByRole('alert')).toHaveTextContent('boom')
    expect(screen.getByRole('button', { name: /retry/i })).toBeInTheDocument()
  })
})

describe('RequireRole', () => {
  it('blocks a player from an admin page', async () => {
    stubApi(player)
    renderRoutes(routes, '/admin')
    expect(await screen.findByRole('heading', { name: 'Not authorized' })).toBeInTheDocument()
    expect(screen.queryByText('admin page')).not.toBeInTheDocument()
  })

  it('lets an admin in', async () => {
    stubApi(admin)
    renderRoutes(routes, '/admin')
    expect(await screen.findByText('admin page')).toBeInTheDocument()
  })
})
