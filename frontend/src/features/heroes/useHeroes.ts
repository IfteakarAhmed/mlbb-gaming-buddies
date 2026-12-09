import { useQuery } from '@tanstack/react-query'
import { getHeroes } from '@/api/client'

export const HEROES_QUERY_KEY = ['heroes'] as const

/** The active hero catalogue. It changes rarely, so keep it fresh for 5 minutes (the server also sends an ETag). */
export function useHeroes() {
  return useQuery({ queryKey: HEROES_QUERY_KEY, queryFn: getHeroes, staleTime: 5 * 60 * 1000 })
}
