import { useState } from 'react';
import { Outlet, useNavigate } from 'react-router-dom';
import { ConfirmDialog } from '../components/ui';
import { useAuth } from '../hooks/useAuth';
import { Navbar } from './Navbar';
import { Sidebar } from './Sidebar';

export function AppLayout() {
  const { user, isCaregiver, logout } = useAuth();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [logoutConfirmOpen, setLogoutConfirmOpen] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const navigate = useNavigate();

  const handleConfirmLogout = async () => {
    setLoggingOut(true);
    try {
      setMobileOpen(false);
      await logout();
      setLogoutConfirmOpen(false);
      navigate('/login', { replace: true });
    } finally {
      setLoggingOut(false);
    }
  };

  return (
    <div className="min-h-screen flex bg-[#050817] text-[#F1F5FF]">
      <Sidebar
        isCaregiver={isCaregiver}
        mobileOpen={mobileOpen}
        onCloseMobile={() => setMobileOpen(false)}
        onLogout={() => setLogoutConfirmOpen(true)}
      />

      <div className="flex flex-1 flex-col min-w-0">
        <Navbar
          user={user}
          isCaregiver={isCaregiver}
          onOpenMobileMenu={() => setMobileOpen(true)}
        />

        <main className="flex-1 px-4 py-6 sm:px-6 lg:px-8 max-w-7xl w-full mx-auto mb-animate-fade">
          <Outlet />
        </main>
      </div>

      <ConfirmDialog
        open={logoutConfirmOpen}
        onClose={() => setLogoutConfirmOpen(false)}
        onConfirm={handleConfirmLogout}
        title="Sign Out"
        message="Are you sure you want to sign out of MindBridge?"
        confirmLabel="Sign Out"
        variant="primary"
        loading={loggingOut}
      />
    </div>
  );
}
