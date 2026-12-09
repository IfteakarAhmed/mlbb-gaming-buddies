import { useQueryClient } from '@tanstack/react-query'
import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router'
import { getMe } from '@/api/client'
import { takeReturnTo } from './returnTo'
import { ME_KEY } from './useMe'

/** Landing page after Google sign-in: load the fresh session, then go where the user was headed. */
export function AuthDonePage() {
  const client = useQueryClient()
  const navigate = useNavigate()
  const started = useRef(false)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    if (started.current) return
    started.current = true
    client
      .fetchQuery({ queryKey: ME_KEY, queryFn: getMe, staleTime: 0 })
      .then((me) => navigate(me ? takeReturnTo() : '/login?error=failed', { replace: true }))
      .catch(() => setFailed(true))
  }, [client, navigate])

  if (failed) return <p role="alert">Could not complete sign-in. Please try again.</p>
  return <p aria-live="polite">Signing you in…</p>
}
