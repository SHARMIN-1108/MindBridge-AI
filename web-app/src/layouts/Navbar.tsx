import { Link, useLocation } from 'react-router-dom';
import { Bell, Bot, Menu, ShieldAlert } from 'lucide-react';
import { AuthUser } from '../types/api';
import { Badge } from '../components/ui';

const ROUTE_TITLES: Array<{ prefix: string; title: string }> = [
  { prefix: '/caregiver/dashboard', title: 'Caregiver Dashboard' },
  { prefix: '/caregiver/medications', title: 'Medications' },
  { prefix: '/caregiver/appointments', title: 'Appointments' },
  { prefix: '/caregiver/family-updates', title: 'Family Updates' },
  { prefix: '/home', title: 'Patient Home' },
  { prefix: '/schedule', title: 'Daily Schedule' },
  { prefix: '/reminders', title: 'Reminders' },
  { prefix: '/daily-check-in', title: 'Daily Check-In' },
  { prefix: '/companion/history', title: 'Companion History' },
  { prefix: '/companion', title: 'AI Companion' },
  { prefix: '/memories/album', title: 'Photo Album' },
  { prefix: '/memories/voice', title: 'Voice Memories' },
  { prefix: '/memories', title: 'Memories' },
  { prefix: '/people', title: 'Important People' },
  { prefix: '/places', title: 'Safe Places' },
  { prefix: '/preferences', title: 'Things I Like' },
  { prefix: '/helpful-info', title: 'Helpful Information' },
  { prefix: '/games', title: 'Brain Games' },
  { prefix: '/progress', title: 'Progress' },
  { prefix: '/family', title: 'Family & Updates' },
  { prefix: '/support', title: 'Support & SOS' },
  { prefix: '/notifications', title: 'Notifications' },
  { prefix: '/profile', title: 'My Profile' },
  { prefix: '/settings', title: 'Settings' },
  { prefix: '/privacy', title: 'Privacy' },
  { prefix: '/about', title: 'About MindBridge' },
];

export interface NavbarProps {
  user: AuthUser | null;
  isCaregiver: boolean;
  onOpenMobileMenu: () => void;
}

export function Navbar({ user, isCaregiver, onOpenMobileMenu }: NavbarProps) {
  const { pathname } = useLocation();
  const matched = ROUTE_TITLES.find((r) => pathname.startsWith(r.prefix));
  const sectionTitle = matched?.title ?? (isCaregiver ? 'Caregiver Workspace' : 'Daily Memory Support');

  const initials = (user?.name || 'MB')
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join('');

  return (
    <header className="sticky top-0 z-30 flex h-16 items-center justify-between gap-4 border-b border-[#1E3A6E] bg-[#0A1022]/95 backdrop-blur-xs px-4 sm:px-6 lg:px-8">
      <div className="flex items-center gap-3 min-w-0">
        <button
          type="button"
          onClick={onOpenMobileMenu}
          aria-label="Open navigation menu"
          className="lg:hidden inline-flex h-10 w-10 items-center justify-center rounded-xl border border-[#274A8A] text-[#F1F5FF] hover:bg-[#050817] cursor-pointer"
        >
          <Menu className="h-5 w-5" />
        </button>

        <div className="min-w-0">
          <p className="text-sm font-bold text-[#F1F5FF] truncate">{sectionTitle}</p>
          <p className="hidden sm:block text-xs text-[#B6C5E0] truncate">
            {isCaregiver ? 'Caregiver Portal' : 'MindBridge'} • {user?.name ?? 'User'}
          </p>
        </div>
      </div>

      <div className="flex items-center gap-2 sm:gap-3">
        {!isCaregiver && (
          <>
            <Link
              to="/companion"
              className="hidden sm:inline-flex items-center gap-1.5 rounded-xl bg-[#102B61] px-3 py-2 text-xs font-bold text-[#38BFFF] hover:bg-[#183B80] transition-colors"
            >
              <Bot className="h-4 w-4" />
              <span>AI Companion</span>
            </Link>
            <Link
              to="/support"
              className="inline-flex items-center gap-1.5 rounded-xl bg-red-950/50 border border-red-800/60 px-3 py-2 text-xs font-bold text-red-300 hover:bg-red-900/60 transition-colors"
            >
              <ShieldAlert className="h-4 w-4" />
              <span className="hidden sm:inline">SOS</span>
            </Link>
          </>
        )}

        <Link
          to="/notifications"
          aria-label="Notifications"
          className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-[#1E3A6E] text-[#F1F5FF] hover:bg-[#050817] transition-colors"
        >
          <Bell className="h-4 w-4" />
        </Link>

        <Link
          to="/profile"
          className="flex items-center gap-2.5 rounded-xl border border-[#1E3A6E] bg-[#0A1022] pl-1.5 pr-3 py-1 hover:bg-[#050817] transition-colors"
        >
          <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-[#147BFF] text-xs font-bold text-white">
            {initials || 'MB'}
          </span>
          <div className="hidden md:flex items-center gap-2">
            <span className="text-xs font-bold text-[#F1F5FF] max-w-[120px] truncate">
              {user?.name ?? 'User'}
            </span>
            <Badge variant="mint" className="uppercase text-[10px]">
              {user?.role ?? 'patient'}
            </Badge>
          </div>
        </Link>
      </div>
    </header>
  );
}
