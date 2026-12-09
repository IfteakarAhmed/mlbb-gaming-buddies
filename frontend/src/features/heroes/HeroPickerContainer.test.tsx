import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import { HeroPickerContainer } from './HeroPickerContainer'

const heroes = [
  { id: 1, name: 'Layla', roleType: 'MARKSMAN', imageUrl: null, active: true },
  { id: 2, name: 'Nana', roleType: 'MAGE', imageUrl: null, active: true },
]

function renderContainer() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  const onChange = vi.fn()
  render(
    <QueryClientProvider client={client}>
      <HeroPickerContainer value={[]} onChange={onChange} />
    </QueryClientProvider>,
  )
  return { onChange }
}

afterEach(() => vi.unstubAllGlobals())

describe('HeroPickerContainer', () => {
  it('shows a loading state, then the heroes', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json(heroes)))
    const { onChange } = renderContainer()
    expect(screen.getByText('Loading heroes…')).toBeInTheDocument()

    await userEvent.click(await screen.findByRole('button', { name: 'Nana' }))
    expect(onChange).toHaveBeenCalledWith([2])
    expect(fetch).toHaveBeenCalledWith('/api/heroes', expect.anything())
  })

  it('shows an error with a working retry', async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(Response.json({ status: 500, detail: 'boom' }, { status: 500 }))
      .mockResolvedValueOnce(Response.json(heroes))
    vi.stubGlobal('fetch', fetchMock)
    renderContainer()

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not load heroes: boom')
    await userEvent.click(screen.getByRole('button', { name: 'Retry' }))
    expect(await screen.findByRole('button', { name: 'Layla' })).toBeInTheDocument()
  })

  it('shows an empty state when the catalogue is empty', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json([])))
    renderContainer()
    expect(await screen.findByText('No heroes are available yet.')).toBeInTheDocument()
  })
})
