import { fireEvent, render, screen } from '@testing-library/react'
import { HeroIcon } from './HeroIcon'

describe('HeroIcon', () => {
  it('shows the image with the hero name as alt text', () => {
    render(<HeroIcon name="Layla" imageUrl="https://img.example.com/layla.png" />)
    const img = screen.getByRole('img', { name: 'Layla' })
    expect(img).toHaveAttribute('src', 'https://img.example.com/layla.png')
    expect(img).toHaveAttribute('loading', 'lazy')
  })

  it('falls back to initials as a labelled image when there is no url', () => {
    render(<HeroIcon name="Layla" imageUrl={null} />)
    const fallback = screen.getByRole('img', { name: 'Layla' })
    expect(fallback).toHaveTextContent('LA')
  })

  it('uses two initials for multi-word and hyphenated names', () => {
    const { rerender } = render(<HeroIcon name="Yi Sun-shin" />)
    expect(screen.getByRole('img', { name: 'Yi Sun-shin' })).toHaveTextContent('YS')
    rerender(<HeroIcon name="Chang'e" />)
    expect(screen.getByRole('img', { name: "Chang'e" })).toHaveTextContent('CH')
  })

  it('falls back to initials when the image fails to load', () => {
    render(<HeroIcon name="Miya" imageUrl="https://img.example.com/broken.png" />)
    fireEvent.error(screen.getByRole('img', { name: 'Miya' }))
    const fallback = screen.getByRole('img', { name: 'Miya' })
    expect(fallback.tagName).toBe('SPAN')
    expect(fallback).toHaveTextContent('MI')
  })

  it('retries when the url changes after a failure', () => {
    const { rerender } = render(<HeroIcon name="Miya" imageUrl="https://img.example.com/broken.png" />)
    fireEvent.error(screen.getByRole('img', { name: 'Miya' }))
    rerender(<HeroIcon name="Miya" imageUrl="https://img.example.com/fixed.png" />)
    expect(screen.getByRole('img', { name: 'Miya' })).toHaveAttribute('src', 'https://img.example.com/fixed.png')
  })

  it('hides decorative icons from assistive tech', () => {
    const { container, rerender } = render(<HeroIcon name="Layla" imageUrl="https://img.example.com/l.png" decorative />)
    expect(screen.queryByRole('img')).not.toBeInTheDocument()
    expect(container.querySelector('img')).toHaveAttribute('alt', '')
    rerender(<HeroIcon name="Layla" decorative />)
    expect(screen.queryByRole('img')).not.toBeInTheDocument()
    expect(container.firstElementChild).toHaveAttribute('aria-hidden', 'true')
  })
})
