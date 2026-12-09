import { useQuery } from '@tanstack/react-query'
import { getMe, type MeResponse, type Role } from '@/api/client'

export const ME_KEY = ['me'] as const

/** `data` is the user, `null` when signed out, `undefined` while loading. */
export function useMe() {
  return useQuery<MeResponse | null>({ queryKey: ME_KEY, queryFn: getMe, staleTime: 60_000 })
}

export function hasRole(me: MeResponse | null | undefined, role: Role): boolean {
  return !!me && me.roles.includes(role)
}
