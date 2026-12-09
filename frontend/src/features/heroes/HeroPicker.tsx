import { useId, useMemo, useRef, useState, type KeyboardEvent } from 'react'
import type { Hero, HeroRole } from '@/api/client'
import { cn } from '@/lib/utils'
import { HeroIcon } from './HeroIcon'
import { HERO_ROLES, HERO_ROLE_LABELS } from './roles'

export interface HeroPickerProps {
  heroes: Hero[]
  /** Selected hero ids. */
  value: number[]
  onChange: (ids: number[]) => void
  /** Allow several heroes (default: pick one; clicking the selected hero clears it). */
  multiple?: boolean
  /** With `multiple`: the most heroes that can be selected. */
  max?: number
  /** Heroes that cannot be chosen right now (e.g. already banned). */
  disabledIds?: number[]
  className?: string
}

const chip =
  'rounded-full border border-border px-3 py-1 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring'

export function HeroPicker({ heroes, value, onChange, multiple = false, max, disabledIds = [], className }: HeroPickerProps) {
  const searchId = useId()
  const [query, setQuery] = useState('')
  const [role, setRole] = useState<HeroRole | null>(null)
  const [focusId, setFocusId] = useState<number | null>(null)
  const gridRef = useRef<HTMLUListElement>(null)

  const visible = useMemo(() => {
    const q = query.trim().toLowerCase()
    return heroes.filter((h) => (!role || h.roleType === role) && (!q || h.name.toLowerCase().includes(q)))
  }, [heroes, query, role])

  const selected = new Set(value)
  const disabled = new Set(disabledIds)
  const atMax = multiple && max !== undefined && value.length >= max
  const isBlocked = (h: Hero) => disabled.has(h.id) || (atMax && !selected.has(h.id))

  // Roving tabindex: exactly one hero is in the Tab order (the focused one, else the first selected, else the first).
  const tabStopId =
    visible.find((h) => h.id === focusId)?.id ?? visible.find((h) => selected.has(h.id))?.id ?? visible[0]?.id

  function toggle(hero: Hero) {
    if (isBlocked(hero)) return
    if (selected.has(hero.id)) onChange(value.filter((id) => id !== hero.id))
    else onChange(multiple ? [...value, hero.id] : [hero.id])
  }

  function focusHero(index: number) {
    const hero = visible[Math.max(0, Math.min(visible.length - 1, index))]
    if (!hero) return
    setFocusId(hero.id)
    gridRef.current?.querySelector<HTMLButtonElement>(`[data-hero-id="${hero.id}"]`)?.focus()
  }

  function columns() {
    const buttons = Array.from(gridRef.current?.querySelectorAll<HTMLButtonElement>('button') ?? [])
    if (buttons.length === 0) return 1
    const top = buttons[0].offsetTop
    return Math.max(1, buttons.filter((b) => b.offsetTop === top).length)
  }

  function onGridKeyDown(e: KeyboardEvent<HTMLUListElement>) {
    const current = visible.findIndex((h) => String(h.id) === (document.activeElement as HTMLElement | null)?.dataset.heroId)
    if (current < 0) return
    const step: Record<string, number> = { ArrowRight: 1, ArrowLeft: -1, ArrowDown: columns(), ArrowUp: -columns() }
    if (e.key in step) focusHero(current + step[e.key])
    else if (e.key === 'Home') focusHero(0)
    else if (e.key === 'End') focusHero(visible.length - 1)
    else return
    e.preventDefault()
  }

  return (
    <div className={cn('space-y-4', className)}>
      <div className="space-y-3">
        <div className="space-y-1">
          <label htmlFor={searchId} className="text-sm font-medium">
            Search heroes
          </label>
          <input
            id={searchId}
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Type a hero name"
            autoComplete="off"
            className="h-10 w-full rounded-md border border-input bg-background px-3 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          />
        </div>
        <div role="group" aria-label="Filter by role" className="flex flex-wrap gap-2">
          <button
            type="button"
            aria-pressed={role === null}
            onClick={() => setRole(null)}
            className={cn(chip, role === null && 'bg-primary text-primary-foreground')}
          >
            All
          </button>
          {HERO_ROLES.map((r) => (
            <button
              key={r}
              type="button"
              aria-pressed={role === r}
              onClick={() => setRole(role === r ? null : r)}
              className={cn(chip, role === r && 'bg-primary text-primary-foreground')}
            >
              {HERO_ROLE_LABELS[r]}
            </button>
          ))}
        </div>
      </div>

      <p role="status" className="text-sm text-muted-foreground">
        {visible.length} {visible.length === 1 ? 'hero' : 'heroes'}
        {multiple && ` · ${value.length}${max !== undefined ? ` of ${max}` : ''} selected`}
      </p>

      {visible.length === 0 ? (
        <p className="rounded-md border border-dashed border-border p-6 text-center text-sm text-muted-foreground">
          No heroes match your search.
        </p>
      ) : (
        <ul
          ref={gridRef}
          aria-label="Heroes"
          onKeyDown={onGridKeyDown}
          className="grid grid-cols-4 gap-2 sm:grid-cols-6 md:grid-cols-8 lg:grid-cols-10"
        >
          {visible.map((hero) => {
            const isSelected = selected.has(hero.id)
            const blocked = isBlocked(hero)
            return (
              <li key={hero.id}>
                <button
                  type="button"
                  data-hero-id={hero.id}
                  aria-pressed={isSelected}
                  aria-disabled={blocked || undefined}
                  tabIndex={hero.id === tabStopId ? 0 : -1}
                  onClick={() => toggle(hero)}
                  onFocus={() => setFocusId(hero.id)}
                  className={cn(
                    'flex w-full flex-col items-center gap-1 rounded-md border border-border p-2 text-xs',
                    'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
                    isSelected && 'border-primary bg-primary/10 ring-2 ring-primary',
                    blocked && 'cursor-not-allowed opacity-40',
                  )}
                >
                  <HeroIcon name={hero.name} imageUrl={hero.imageUrl} size="lg" decorative />
                  <span className="w-full truncate text-center">{hero.name}</span>
                </button>
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}
