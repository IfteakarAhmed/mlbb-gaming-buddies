import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { HomePage } from './HomePage'

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <HomePage />
    </QueryClientProvider>,
  )
}

afterEach(() => vi.unstubAllGlobals())

describe('HomePage', () => {
  it('shows loading, then the backend status', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(Response.json({ status: 'UP', time: '2026-01-01T00:00:00Z' })),
    )
    renderPage()
    expect(screen.getByText(/checking backend/i)).toBeInTheDocument()
    expect(await screen.findByText('Backend: UP')).toBeInTheDocument()
  })

  it('shows an error state with the problem detail', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(Response.json({ status: 500, detail: 'Unexpected server error' }, { status: 500 })),
    )
    renderPage()
    expect(await screen.findByRole('alert')).toHaveTextContent('Unexpected server error')
    expect(screen.getByRole('button', { name: /retry/i })).toBeInTheDocument()
  })
})
