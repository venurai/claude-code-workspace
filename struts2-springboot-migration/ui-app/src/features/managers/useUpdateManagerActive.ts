import { useMutation, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '../../api/client'
import type { components } from '../../api/types'

export type ActivationRequest = components['schemas']['ActivationRequest']
export type ActivationResponse = components['schemas']['ActivationResponse']

export interface ActivationVariables {
  id: number
  active: boolean
}

/** Activate or deactivate a manager (F2, PATCH /managers/{id}/active). Refreshes the search results on success. */
export function useUpdateManagerActive() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: async ({ id, active }: ActivationVariables) => {
      const body: ActivationRequest = { active }
      const response = await apiClient.patch<ActivationResponse>(`/managers/${id}/active`, body)
      return response.data
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['managers', 'search'] }),
  })
}
