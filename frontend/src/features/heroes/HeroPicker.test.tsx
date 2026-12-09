import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import type { Hero } from '@/api/client'
import { HeroPicker, type HeroPickerProps } from './HeroPicker'

const heroes: Hero[] = [
  { id: 1, name: 'Alucard', roleType: 'FIGHTER', imageUrl: null, active: true },
  { id: 2, name: 'Eudora', roleType: 'MAGE', imageUrl: null, active: true },
  { id: 3, name: 'Layla', roleType: 'MARKSMAN', imageUrl: null, active: true },
  { id: 4, name: 'Nana', roleType: 'MAGE', imageUrl: null, active: true },
  { id: 5, name: 'Tigreal', roleType: 'TANK', imageUrl: null, active: true },
]

/** Controlled wrapper so selection state behaves like real usage. */
function Harness(props: Partial<HeroPickerProps> & { onChangeSpy?: (ids: number[]) => void }) {
  const { onChangeSpy, ...rest } = props
  const [value, setValue] = useState<number[]>(rest.value ?? [])
  return (
    <HeroPicker
      heroes={heroes}
      {...rest}
      value={value}
      onChange={(ids) => {
        setValue(ids)
        onChangeSpy?.(ids)
      }}
    />
  )
}

const hero = (name: string) => screen.getByRole('button', { name })
const names = () => within(screen.getByRole('list', { name: 'Heroes' })).getAllByRole('button').map((b) => b.lastElementChild?.textContent)

describe('HeroPicker', () => {
  it('renders every hero and the count', () => {
    render(<Harness />)
    expect(names()).toEqual(['Alucard', 'Eudora', 'Layla', 'Nana', 'Tigreal'])
    expect(screen.getByRole('status')).toHaveTextContent('5 heroes')
  })

  it('filters by search text, ignoring case', async () => {
    render(<Harness />)
    await userEvent.type(screen.getByLabelText('Search heroes'), 'NA')
    expect(names()).toEqual(['Nana'])
    expect(screen.getByRole('status')).toHaveTextContent('1 hero')
  })

  it('filters by role, toggles off, and combines with search', async () => {
    render(<Harness />)
    const mage = screen.getByRole('button', { name: 'Mage' })
    await userEvent.click(mage)
    expect(mage).toHaveAttribute('aria-pressed', 'true')
    expect(names()).toEqual(['Eudora', 'Nana'])

    await userEvent.type(screen.getByLabelText('Search heroes'), 'eu')
    expect(names()).toEqual(['Eudora'])

    await userEvent.clear(screen.getByLabelText('Search heroes'))
    await userEvent.click(mage)
    expect(mage).toHaveAttribute('aria-pressed', 'false')
    expect(screen.getByRole('button', { name: 'All' })).toHaveAttribute('aria-pressed', 'true')
    expect(names()).toHaveLength(5)
  })

  it('shows an empty state when nothing matches', async () => {
    render(<Harness />)
    await userEvent.type(screen.getByLabelText('Search heroes'), 'zzz')
    expect(screen.getByText('No heroes match your search.')).toBeInTheDocument()
    expect(screen.queryByRole('list', { name: 'Heroes' })).not.toBeInTheDocument()
    expect(screen.getByRole('status')).toHaveTextContent('0 heroes')
  })

  it('single mode: selects one hero, replaces it, and clears on second click', async () => {
    const spy = vi.fn()
    render(<Harness onChangeSpy={spy} />)
    await userEvent.click(hero('Layla'))
    expect(spy).toHaveBeenLastCalledWith([3])
    expect(hero('Layla')).toHaveAttribute('aria-pressed', 'true')

    await userEvent.click(hero('Nana'))
    expect(spy).toHaveBeenLastCalledWith([4])
    expect(hero('Layla')).toHaveAttribute('aria-pressed', 'false')

    await userEvent.click(hero('Nana'))
    expect(spy).toHaveBeenLastCalledWith([])
  })

  it('multiple mode: accumulates, deselects, and enforces max', async () => {
    const spy = vi.fn()
    render(<Harness multiple max={2} onChangeSpy={spy} />)
    expect(screen.getByRole('status')).toHaveTextContent('0 of 2 selected')

    await userEvent.click(hero('Alucard'))
    await userEvent.click(hero('Layla'))
    expect(spy).toHaveBeenLastCalledWith([1, 3])
    expect(screen.getByRole('status')).toHaveTextContent('2 of 2 selected')

    spy.mockClear()
    await userEvent.click(hero('Nana'))
    expect(spy).not.toHaveBeenCalled()
    expect(hero('Nana')).toHaveAttribute('aria-disabled', 'true')

    await userEvent.click(hero('Alucard'))
    expect(spy).toHaveBeenLastCalledWith([3])
    expect(hero('Nana')).not.toHaveAttribute('aria-disabled')
  })

  it('does not select disabled heroes', async () => {
    const spy = vi.fn()
    render(<Harness disabledIds={[5]} onChangeSpy={spy} />)
    expect(hero('Tigreal')).toHaveAttribute('aria-disabled', 'true')
    await userEvent.click(hero('Tigreal'))
    expect(spy).not.toHaveBeenCalled()
  })

  it('is keyboard accessible: one tab stop, arrows move focus, Enter and Space select', async () => {
    const spy = vi.fn()
    render(<Harness multiple onChangeSpy={spy} />)

    await userEvent.tab() // search
    await userEvent.tab() // All
    for (let i = 0; i < 7; i++) await userEvent.tab() // 6 role chips, then the single hero tab stop
    expect(hero('Alucard')).toHaveFocus()
    expect(hero('Eudora')).toHaveAttribute('tabindex', '-1')

    await userEvent.keyboard('{ArrowRight}')
    expect(hero('Eudora')).toHaveFocus()
    await userEvent.keyboard('{Enter}')
    expect(spy).toHaveBeenLastCalledWith([2])

    await userEvent.keyboard('{End}')
    expect(hero('Tigreal')).toHaveFocus()
    await userEvent.keyboard(' ')
    expect(spy).toHaveBeenLastCalledWith([2, 5])

    await userEvent.keyboard('{Home}')
    expect(hero('Alucard')).toHaveFocus()
    await userEvent.keyboard('{ArrowLeft}')
    expect(hero('Alucard')).toHaveFocus() // clamped at the start
  })

  it('exposes pressed state and an accessible name for every hero', () => {
    render(<Harness value={[2]} />)
    expect(hero('Eudora')).toHaveAttribute('aria-pressed', 'true')
    expect(hero('Alucard')).toHaveAttribute('aria-pressed', 'false')
    expect(hero('Eudora')).toHaveAttribute('tabindex', '0') // selected hero is the tab stop
  })
})
