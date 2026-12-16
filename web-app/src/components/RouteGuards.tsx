import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { Loader2 } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';

function SessionBootLoader() {
  return (
    <div className="min-h-screen flex flex-col items-center justify-center bg-[#050817] text-[#F1F5FF] gap-3">
      <Loader2 className="h-8 w-8 animate-spin text-[#38BFFF]" />
      <p className="text-sm font-semibold text-[#B6C5E0]">Restoring MindBridge session...</p>
    </div>
  );
}

export function ProtectedRoute() {
  const { isAuthenticated, isBootstrapping } = useAuth();
  const location = useLocation();
  if (isBootstrapping) return <SessionBootLoader />;
  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }
  return <Outlet />;
}

export function PatientOnlyRoute() {
  const { isAuthenticated, isCaregiver, isBootstrapping } = useAuth();
  if (isBootstrapping) return <SessionBootLoader />;
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  if (isCaregiver) return <Navigate to="/caregiver/dashboard" replace />;
  return <Outlet />;
}

export function CaregiverOnlyRoute() {
  const { isAuthenticated, isCaregiver, isBootstrapping } = useAuth();
  if (isBootstrapping) return <SessionBootLoader />;
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  if (!isCaregiver) return <Navigate to="/home" replace />;
  return <Outlet />;
}

export function PublicOnlyRoute() {
  const { isAuthenticated, isCaregiver, isBootstrapping } = useAuth();
  if (isBootstrapping) return <SessionBootLoader />;
  if (isAuthenticated) {
    return <Navigate to={isCaregiver ? '/caregiver/dashboard' : '/home'} replace />;
  }
  return <Outlet />;
}
