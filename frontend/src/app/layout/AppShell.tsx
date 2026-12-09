import { NavLink, Outlet } from 'react-router'
import { Button } from '@/components/ui/button'
import { hasRole, useMe } from '@/features/auth/useMe'
import { useLogout } from '@/features/auth/useLogout'

const navClass = ({ isActive }: { isActive: boolean }) =>
  `rounded-md px-3 py-2 text-sm font-medium focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring ${
    isActive ? 'bg-secondary text-foreground' : 'text-muted-foreground hover:text-foreground'
  }`

export function AppShell() {
  const me = useMe()
  const logout = useLogout()
  return (
    <div className="flex min-h-svh flex-col">
      <a
        href="#main"
        className="sr-only focus:not-sr-only focus:absolute focus:left-2 focus:top-2 focus:z-50 focus:rounded-md focus:bg-background focus:px-3 focus:py-2"
      >
        Skip to content
      </a>
      <header className="border-b">
        <div className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-x-4 gap-y-2 px-4 py-3">
          <span className="text-base font-semibold">MLBB Gaming Buddies</span>
          <nav aria-label="Main" className="flex gap-1">
            <NavLink to="/" end className={navClass}>
              Home
            </NavLink>
            {hasRole(me.data, 'ADMIN') && (
              <NavLink to="/admin" className={navClass}>
                Admin
              </NavLink>
            )}
            {me.data && (
              <NavLink to="/account" className={navClass}>
                {me.data.name}
              </NavLink>
            )}
            {me.data === null && (
              <NavLink to="/login" className={navClass}>
                Log in
              </NavLink>
            )}
            {me.data && (
              <Button variant="ghost" onClick={() => logout.mutate()} disabled={logout.isPending}>
                Log out
              </Button>
            )}
          </nav>
        </div>
      </header>
      <main id="main" className="mx-auto w-full max-w-5xl flex-1 px-4 py-6">
        <Outlet />
      </main>
      <footer className="border-t">
        <p className="mx-auto max-w-5xl px-4 py-4 text-sm text-muted-foreground">
          Community auction tournaments for Mobile Legends players.
        </p>
      </footer>
    </div>
  )
}
