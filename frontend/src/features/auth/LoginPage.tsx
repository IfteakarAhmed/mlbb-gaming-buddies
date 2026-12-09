import { useEffect } from 'react'
import { Navigate, useSearchParams } from 'react-router'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { safeReturnTo, saveReturnTo } from './returnTo'
import { useMe } from './useMe'

const ERRORS: Record<string, string> = {
  banned: 'This account has been banned and cannot sign in.',
  failed: 'Sign-in failed. Please try again.',
}

export function LoginPage() {
  const [params] = useSearchParams()
  const me = useMe()
  const returnTo = params.get('returnTo')
  const error = params.get('error')

  useEffect(() => saveReturnTo(returnTo), [returnTo])

  if (me.data) return <Navigate to={safeReturnTo(returnTo) ?? '/'} replace />

  return (
    <section className="mx-auto max-w-sm space-y-4">
      <Card>
        <CardHeader>
          <CardTitle>Log in</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          {error && (
            <p role="alert" className="text-destructive">
              {ERRORS[error] ?? ERRORS.failed}
            </p>
          )}
          <a
            href="/oauth2/authorization/google"
            className="inline-flex h-9 w-full items-center justify-center rounded-lg bg-primary px-3 text-sm font-medium text-primary-foreground hover:bg-primary/80 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
          >
            Continue with Google
          </a>
        </CardContent>
      </Card>
    </section>
  )
}
