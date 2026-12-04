import { useQuery } from '@tanstack/react-query';
import { configApi } from '../lib/api';

/** Server feature flags; fetched once per page load. */
export function useConfig() {
  return useQuery({ queryKey: ['config'], queryFn: configApi.get, staleTime: Infinity, retry: false });
}
