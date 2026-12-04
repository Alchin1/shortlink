import { useQuery } from '@tanstack/react-query';
import { ApiError, authApi } from '../lib/api';
import type { User } from '../lib/types';

export const ME_KEY = ['me'] as const;

/** The signed-in user, or null for visitors. Treats 401 as "signed out" rather than an error. */
export function useAuth() {
  const query = useQuery<User | null>({
    queryKey: ME_KEY,
    queryFn: async () => {
      try {
        return await authApi.me();
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) return null;
        throw error;
      }
    },
    staleTime: 5 * 60_000,
    retry: false,
  });
  return { user: query.data ?? null, isLoading: query.isPending, error: query.error };
}
