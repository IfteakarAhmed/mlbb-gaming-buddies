import { Navigate, Outlet, useLocation } from 'react-router'
import { Button } from '@/components/ui/button'
import { useMe } from './useMe'

/** Route guard (UI convenience only: the backend enforces every permission). */
export function RequireAuth() {
  const me = useMe()
  const location = useLocation()

  if (me.isPending) return <p aria-live="polite">Loading…</p>
  if (me.isError) {
    return (
      <div className="space-y-3">
        <p role="alert">Could not check your session: {me.error.message}</p>
        <Button variant="outline" onClick={() => me.refetch()}>
          Retry
        </Button>
      </div>
    )
  }
  if (me.data === null) {
    const returnTo = encodeURIComponent(location.pathname + location.search)
    return <Navigate to={`/login?returnTo=${returnTo}`} replace />
  }
  return <Outlet />
}
