import { Navigate, Outlet, useLocation } from 'react-router';
import { useAuth } from '../features/auth/AuthProvider';
import { PageLoader } from './PageLoader';

export function RequireActive() {
  const { user, loading } = useAuth();
  const location = useLocation();
  if (loading) {
    return <PageLoader />;
  }
  const returnTo = encodeURIComponent(`${location.pathname}${location.search}`);
  if (!user) {
    return <Navigate to={`/auth?returnTo=${returnTo}`} replace />;
  }
  if (user.status === 'PROFILE_INCOMPLETE') {
    return <Navigate to={`/auth/complete-profile?returnTo=${returnTo}`} replace />;
  }
  return <Outlet />;
}
