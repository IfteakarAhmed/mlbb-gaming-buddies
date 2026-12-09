import { useQuery } from '@tanstack/react-query'
import { getHealth } from '@/api/client'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'

export function HomePage() {
  const health = useQuery({ queryKey: ['health'], queryFn: getHealth })

  return (
    <section className="space-y-6">
      <h1 className="text-3xl font-semibold">MLBB Gaming Buddies</h1>
      <Card>
        <CardHeader>
          <CardTitle>Backend status</CardTitle>
        </CardHeader>
        <CardContent aria-live="polite">
          {health.isPending && <p>Checking backend…</p>}
          {health.isError && (
            <div className="space-y-3">
              <p role="alert">Backend unreachable: {health.error.message}</p>
              <Button variant="outline" onClick={() => health.refetch()}>
                Retry
              </Button>
            </div>
          )}
          {health.isSuccess && <p>Backend: {health.data.status}</p>}
        </CardContent>
      </Card>
    </section>
  )
}
