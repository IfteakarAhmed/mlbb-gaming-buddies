import { Button } from '@/components/ui/button'
import { HeroPicker, type HeroPickerProps } from './HeroPicker'
import { useHeroes } from './useHeroes'

/** HeroPicker wired to the catalogue, with loading, empty and error states. */
export function HeroPickerContainer(props: Omit<HeroPickerProps, 'heroes'>) {
  const heroes = useHeroes()

  if (heroes.isPending) {
    return (
      <div role="status" aria-live="polite" className="space-y-3">
        <p className="text-sm text-muted-foreground">Loading heroes…</p>
        <div aria-hidden className="grid grid-cols-4 gap-2 sm:grid-cols-6 md:grid-cols-8">
          {Array.from({ length: 16 }, (_, i) => (
            <div key={i} className="h-24 animate-pulse rounded-md bg-muted" />
          ))}
        </div>
      </div>
    )
  }
  if (heroes.isError) {
    return (
      <div className="space-y-3">
        <p role="alert">Could not load heroes: {heroes.error.message}</p>
        <Button variant="outline" onClick={() => heroes.refetch()}>
          Retry
        </Button>
      </div>
    )
  }
  if (heroes.data.length === 0) {
    return <p className="text-sm text-muted-foreground">No heroes are available yet.</p>
  }
  return <HeroPicker heroes={heroes.data} {...props} />
}
