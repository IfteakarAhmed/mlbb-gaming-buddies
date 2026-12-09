import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router'
import { logout } from '@/api/client'
import { ME_KEY } from './useMe'

export function useLogout() {
  const client = useQueryClient()
  const navigate = useNavigate()
  return useMutation({
    mutationFn: logout,
    onSuccess: () => {
      client.setQueryData(ME_KEY, null)
      navigate('/')
    },
  })
}
