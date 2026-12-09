const KEY = 'returnTo'

/** Only same-site absolute paths are allowed, so the login flow can't be used as an open redirect. */
export function safeReturnTo(value: string | null | undefined): string | null {
  if (!value || !value.startsWith('/') || value.startsWith('//') || value.startsWith('/\\')) return null
  if (value.startsWith('/login') || value.startsWith('/auth/')) return null
  return value
}

export function saveReturnTo(value: string | null) {
  const safe = safeReturnTo(value)
  if (safe) sessionStorage.setItem(KEY, safe)
}

export function takeReturnTo(): string {
  const stored = safeReturnTo(sessionStorage.getItem(KEY))
  sessionStorage.removeItem(KEY)
  return stored ?? '/'
}
