import { useQuery } from '@tanstack/react-query'
import { apiClient } from '../../api/client'
import type { components } from '../../api/types'
import type { ManagerSearchQuery } from './searchForm'

export type ManagerSearchResponse = components['schemas']['ManagerSearchResponse']

/** Search managers (F1). The query is the full set of parameters, including paging. */
export function useManagerSearch(query: ManagerSearchQuery) {
  return useQuery({
    queryKey: ['managers', 'search', query],
    queryFn: async () => {
      const response = await apiClient.get<ManagerSearchResponse>('/managers', { params: query })
      return response.data
    },
  })
}
