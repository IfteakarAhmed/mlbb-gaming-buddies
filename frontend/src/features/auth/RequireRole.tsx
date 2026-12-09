import { Link, Outlet } from 'react-router'
import type { Role } from '@/api/client'
import { hasRole, useMe } from './useMe'

/** Use inside RequireAuth. UI convenience only: the backend enforces every permission. */
export function RequireRole({ role }: { role: Role }) {
  const me = useMe()
  if (me.isPending) return <p aria-live="polite">Loading…</p>
  if (!hasRole(me.data, role)) {
    return (
      <section>
        <h1 className="text-2xl font-semibold">Not authorized</h1>
        <p className="mt-2 text-muted-foreground">
          You don't have access to this page. <Link className="underline" to="/">Back to home</Link>
        </p>
      </section>
    )
  }
  return <Outlet />
}
