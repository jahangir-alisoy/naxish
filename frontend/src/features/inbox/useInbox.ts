import { useQuery } from '@tanstack/react-query';
import { accountApi } from '../../shared/api/endpoints';
import { useAuth } from '../auth/AuthProvider';

export function useInbox() {
  const { isActive } = useAuth();
  return useQuery({ queryKey: ['inbox'], queryFn: accountApi.inbox, enabled: isActive, staleTime: 30_000, refetchInterval: 60_000 });
}
