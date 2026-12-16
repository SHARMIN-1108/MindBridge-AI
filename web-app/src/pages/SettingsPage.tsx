import { Link } from 'react-router-dom';
import { ChevronRight, Heart, Info, Lock, User } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui';
import { useAuth } from '../hooks/useAuth';

export function SettingsPage() {
  const { isCaregiver } = useAuth();

  const links = [
    { to: '/profile', label: 'My Profile', desc: 'Name, photo, and account details', icon: User },
    ...(!isCaregiver
      ? [
          { to: '/preferences', label: 'Things I Like', desc: 'Favorite activities, music, and foods', icon: Heart },
          { to: '/helpful-info', label: 'Helpful Information', desc: 'Preferred name and communication style', icon: Info },
        ]
      : []),
    { to: '/privacy', label: 'Privacy & Sharing', desc: 'Review who has access to your care data', icon: Lock },
    { to: '/about', label: 'About MindBridge', desc: 'Application version and support details', icon: Info },
  ];

  return (
    <div className="space-y-6 max-w-3xl">
      <PageHeader title="Settings" subtitle="Manage your MindBridge preferences and account controls." />

      <Card>
        <CardHeader>
          <div>
            <CardTitle>Account &amp; Care Settings</CardTitle>
            <CardDescription>Select a section to view or update.</CardDescription>
          </div>
        </CardHeader>
        <CardContent className="divide-y divide-[#162B54]">
          {links.map(({ to, label, desc, icon: Icon }) => (
            <Link
              key={to}
              to={to}
              className="flex items-center justify-between gap-4 py-3.5 hover:bg-[#111F3D] px-2 rounded-xl transition"
            >
              <div className="flex items-center gap-3">
                <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#102B61] text-[#38BFFF]">
                  <Icon className="h-5 w-5" />
                </span>
                <div>
                  <p className="font-bold text-sm text-[#F1F5FF]">{label}</p>
                  <p className="text-xs text-[#B6C5E0]">{desc}</p>
                </div>
              </div>
              <ChevronRight className="h-4 w-4 text-[#B6C5E0]" />
            </Link>
          ))}
        </CardContent>
      </Card>
    </div>
  );
}
