import { screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { LoginPage } from './LoginPage'
import { safeReturnTo, saveReturnTo, takeReturnTo } from './returnTo'
import { player, renderRoutes, stubApi } from './testUtils'

beforeEach(() => sessionStorage.clear())
afterEach(() => vi.unstubAllGlobals())

const routes = [
  { path: '/login', element: <LoginPage /> },
  { path: '/account', element: <p>account page</p> },
  { path: '/', element: <p>home page</p> },
]

describe('safeReturnTo', () => {
  it.each([
    ['/account', '/account'],
    ['/teams/3?x=1', '/teams/3?x=1'],
    ['//evil.example', null],
    ['/\\evil.example', null],
    ['https://evil.example', null],
    ['javascript:alert(1)', null],
    ['/login?returnTo=/login', null],
    ['', null],
    [null, null],
  ])('%s -> %s', (input, expected) => expect(safeReturnTo(input)).toBe(expected))

  it('stores only safe values and consumes them once', () => {
    saveReturnTo('//evil.example')
    expect(takeReturnTo()).toBe('/')
    saveReturnTo('/account')
    expect(takeReturnTo()).toBe('/account')
    expect(takeReturnTo()).toBe('/')
  })
})

describe('LoginPage', () => {
  it('offers Google sign-in and remembers a safe returnTo', async () => {
    stubApi(null)
    renderRoutes(routes, '/login?returnTo=%2Faccount')
    const link = await screen.findByRole('link', { name: /continue with google/i })
    expect(link).toHaveAttribute('href', '/oauth2/authorization/google')
    expect(sessionStorage.getItem('returnTo')).toBe('/account')
  })

  it('ignores an unsafe returnTo', async () => {
    stubApi(null)
    renderRoutes(routes, '/login?returnTo=%2F%2Fevil.example')
    await screen.findByRole('link', { name: /continue with google/i })
    expect(sessionStorage.getItem('returnTo')).toBeNull()
  })

  it('explains a banned account', async () => {
    stubApi(null)
    renderRoutes(routes, '/login?error=banned')
    expect(await screen.findByRole('alert')).toHaveTextContent(/banned/i)
  })

  it('sends already signed-in users onward', async () => {
    stubApi(player)
    renderRoutes(routes, '/login?returnTo=%2Faccount')
    expect(await screen.findByText('account page')).toBeInTheDocument()
  })
})
