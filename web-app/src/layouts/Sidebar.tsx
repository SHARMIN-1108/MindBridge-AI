import React from 'react';
import { Link, NavLink } from 'react-router-dom';
import {
  Bell,
  Bot,
  Calendar,
  CalendarClock,
  CheckSquare,
  FileText,
  Gamepad2,
  Heart,
  HeartHandshake,
  History,
  Home,
  ImagePlus,
  Images,
  Info,
  LayoutDashboard,
  Lock,
  LogOut,
  MapPin,
  MessageSquareHeart,
  Mic,
  Pill,
  Settings,
  ShieldAlert,
  TrendingUp,
  User,
  Users,
  X,
} from 'lucide-react';
import { cn } from '../utilities/cn';

export interface NavGroup {
  label: string;
  items: Array<{
    to: string;
    label: string;
    icon: React.ComponentType<{ className?: string }>;
  }>;
}

const PATIENT_NAV_GROUPS: NavGroup[] = [
  {
    label: 'Daily Care',
    items: [
      { to: '/home', label: 'Home', icon: Home },
      { to: '/schedule', label: 'Daily Schedule', icon: Calendar },
      { to: '/reminders', label: 'Reminders', icon: CalendarClock },
      { to: '/daily-check-in', label: 'Daily Check-In', icon: CheckSquare },
    ],
  },
  {
    label: 'AI Companion',
    items: [
      { to: '/companion', label: 'AI Companion', icon: Bot },
      { to: '/companion/history', label: 'AI Conversations', icon: History },
    ],
  },
  {
    label: 'Memories & Media',
    items: [
      { to: '/memories', label: 'Memory Journey', icon: Images },
      { to: '/memories/add', label: 'Add Memory', icon: ImagePlus },
      { to: '/memories/album', label: 'Family Album', icon: Images },
      { to: '/memories/voice', label: 'Voice Memories', icon: Mic },
    ],
  },
  {
    label: 'People, Places & Info',
    items: [
      { to: '/people', label: 'Important People', icon: Users },
      { to: '/places', label: 'Safe Places', icon: MapPin },
      { to: '/preferences', label: 'Things I Like', icon: Heart },
      { to: '/helpful-info', label: 'Helpful Info', icon: FileText },
    ],
  },
  {
    label: 'Wellbeing & Family',
    items: [
      { to: '/games', label: 'Brain Games', icon: Gamepad2 },
      { to: '/progress', label: 'Activity Progress', icon: TrendingUp },
      { to: '/family', label: 'Family Connection', icon: Users },
      { to: '/family/updates', label: 'Family Updates', icon: MessageSquareHeart },
      { to: '/support', label: 'Support & SOS', icon: ShieldAlert },
    ],
  },
  {
    label: 'Account',
    items: [
      { to: '/notifications', label: 'Notifications', icon: Bell },
      { to: '/profile', label: 'My Profile', icon: User },
      { to: '/settings', label: 'Settings', icon: Settings },
      { to: '/privacy', label: 'Privacy', icon: Lock },
      { to: '/about', label: 'About', icon: Info },
    ],
  },
];

const CAREGIVER_NAV_GROUPS: NavGroup[] = [
  {
    label: 'Care Overview',
    items: [
      { to: '/caregiver/dashboard', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/schedule', label: 'Patient Schedule', icon: Calendar },
      { to: '/reminders', label: 'Reminders', icon: CalendarClock },
      { to: '/caregiver/medications', label: 'Medications', icon: Pill },
      { to: '/caregiver/appointments', label: 'Appointments', icon: Calendar },
    ],
  },
  {
    label: 'Memory & Wellbeing',
    items: [
      { to: '/memories', label: 'Memory Journey', icon: Images },
      { to: '/progress', label: 'Progress', icon: TrendingUp },
      { to: '/caregiver/family-updates', label: 'Family & Links', icon: MessageSquareHeart },
      { to: '/support', label: 'Support & SOS', icon: ShieldAlert },
    ],
  },
  {
    label: 'Account',
    items: [
      { to: '/notifications', label: 'Notifications', icon: Bell },
      { to: '/profile', label: 'My Profile', icon: User },
      { to: '/settings', label: 'Settings', icon: Settings },
      { to: '/about', label: 'About', icon: Info },
    ],
  },
];

export interface SidebarProps {
  isCaregiver: boolean;
  mobileOpen: boolean;
  onCloseMobile: () => void;
  onLogout: () => void;
}

export function Sidebar({ isCaregiver, mobileOpen, onCloseMobile, onLogout }: SidebarProps) {
  const groups = isCaregiver ? CAREGIVER_NAV_GROUPS : PATIENT_NAV_GROUPS;

  const content = (
    <div className="flex h-full flex-col bg-[#0A1022] text-white">
      <div className="flex items-center justify-between px-5 py-5 border-b border-white/10">
        <Link
          to={isCaregiver ? '/caregiver/dashboard' : '/home'}
          onClick={onCloseMobile}
          className="flex items-center gap-3"
        >
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#147BFF] text-white shadow-xs">
            <HeartHandshake className="h-5 w-5" />
          </span>
          <div>
            <div className="text-base font-extrabold tracking-tight leading-tight">MindBridge</div>
            <div className="text-[11px] font-medium text-[#A5EFFF]">
              {isCaregiver ? 'Caregiver Portal' : 'Memory Care'}
            </div>
          </div>
        </Link>

        <button
          type="button"
          onClick={onCloseMobile}
          aria-label="Close navigation menu"
          className="lg:hidden rounded-lg p-1.5 text-teal-100 hover:bg-[#0D1730]/10 cursor-pointer"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
        {groups.map((group) => (
          <div key={group.label}>
            <p className="px-3 mb-2 text-[11px] font-bold uppercase tracking-wider text-[#A5EFFF]/80">
              {group.label}
            </p>
            <div className="space-y-1">
              {group.items.map(({ to, label, icon: Icon }) => (
                <NavLink
                  key={to}
                  to={to}
                  onClick={onCloseMobile}
                  className={({ isActive }) =>
                    cn(
                      'flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-semibold transition-colors duration-150',
                      isActive
                        ? 'bg-[#102B61] text-[#A5EFFF] shadow-xs'
                        : 'text-[#B6C5E0] hover:bg-[#0D1730]/10 hover:text-white',
                    )
                  }
                >
                  <Icon className="h-4 w-4 shrink-0" />
                  <span className="truncate">{label}</span>
                </NavLink>
              ))}
            </div>
          </div>
        ))}
      </nav>

      <div className="p-4 border-t border-white/10">
        <button
          type="button"
          onClick={onLogout}
          className="flex w-full items-center justify-center gap-2 rounded-xl border border-white/20 bg-[#0D1730]/10 px-4 py-2.5 text-sm font-semibold text-white hover:bg-[#0D1730]/15 transition-colors cursor-pointer"
        >
          <LogOut className="h-4 w-4" />
          <span>Sign Out</span>
        </button>
      </div>
    </div>
  );

  return (
    <>
      {/* Desktop persistent sidebar */}
      <aside className="hidden lg:block lg:w-64 lg:shrink-0 lg:sticky lg:top-0 lg:h-screen">
        {content}
      </aside>

      {/* Tablet & Mobile slide-over drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-40 lg:hidden flex">
          <div
            className="fixed inset-0 bg-[#050817]/50 backdrop-blur-[1px] mb-animate-fade"
            onClick={onCloseMobile}
          />
          <aside className="relative z-50 w-72 max-w-[82vw] h-full shadow-2xl">
            {content}
          </aside>
        </div>
      )}
    </>
  );
}
