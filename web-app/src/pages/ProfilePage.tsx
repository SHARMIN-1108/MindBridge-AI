import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, Camera, ChevronRight, Heart, RefreshCw, Settings, User, Users } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Badge, Button, Card, CardContent, CardSkeleton, Input } from '../components/ui';
import { useAuth } from '../hooks/useAuth';
import { useToast } from '../hooks/useToast';
import { ApiError, profileService } from '../services';
import { resolveMediaUrl } from '../utilities/media';

export function ProfilePage() {
  const { user, refreshSession } = useAuth();
  const { showToast } = useToast();

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [name, setName] = useState(user?.name || '');
  const [email, setEmail] = useState(user?.email || '');
  const [role, setRole] = useState(user?.role || 'patient');
  const [profilePicture, setProfilePicture] = useState<string | null>(null);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const loadProfile = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await profileService.fetchProfile();
      const p = res.profile ?? res.user ?? res.data;
      if (p) {
        setName(p.name || '');
        setEmail(p.email || '');
        setRole(p.role || 'patient');
        setProfilePicture(p.profile_picture || null);
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load profile.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadProfile();
  }, [loadProfile]);

  useEffect(() => {
    return () => {
      if (previewUrl) URL.revokeObjectURL(previewUrl);
    };
  }, [previewUrl]);

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0] || null;
    setSelectedFile(file);
    setPreviewUrl((prev) => {
      if (prev) URL.revokeObjectURL(prev);
      return file ? URL.createObjectURL(file) : null;
    });
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      showToast({ type: 'warning', title: 'Name Required', description: 'Please enter your name.' });
      return;
    }
    setSaving(true);
    try {
      await profileService.updateProfile({
        name: name.trim(),
        profileImage: selectedFile,
      });
      await refreshSession();
      await loadProfile();
      setSelectedFile(null);
      setPreviewUrl(null);
      showToast({ type: 'success', title: 'Profile Updated', description: 'Your profile changes were saved.' });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Update Failed',
        description: err instanceof ApiError ? err.message : 'Could not update profile.',
      });
    } finally {
      setSaving(false);
    }
  };

  const avatarSrc = previewUrl || resolveMediaUrl(profilePicture);

  return (
    <div className="space-y-6 max-w-2xl">
      <PageHeader
        title="My Profile"
        subtitle="Manage your personal details and profile photo."
        actions={
          <Button variant="outline" size="sm" onClick={loadProfile} leftIcon={<RefreshCw className="h-4 w-4" />}>
            Refresh
          </Button>
        }
      />

      {error && (
        <Card className="border-red-800/60 bg-red-950/50">
          <div className="flex items-center justify-between gap-3 text-red-200 text-sm">
            <div className="flex items-center gap-2">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
            <Button variant="outline" size="sm" onClick={loadProfile}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {loading ? (
        <CardSkeleton lines={4} />
      ) : (
        <Card>
          <CardContent>
            <form onSubmit={handleSave} className="space-y-5">
              <div className="flex items-center gap-4">
                <div className="h-20 w-20 rounded-2xl bg-[#102B61] border border-[#258BFF]/50 flex items-center justify-center overflow-hidden shrink-0">
                  {avatarSrc ? (
                    <img src={avatarSrc} alt={name} className="h-full w-full object-cover" />
                  ) : (
                    <User className="h-8 w-8 text-[#38BFFF]" />
                  )}
                </div>
                <div className="space-y-1.5">
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-[#F1F5FF]">{name || 'User'}</span>
                    <Badge variant="mint" className="uppercase">
                      {role}
                    </Badge>
                  </div>
                  <label className="inline-flex items-center gap-1.5 rounded-xl border border-[#274A8A] bg-[#0D1730] px-3 py-1.5 text-xs font-bold text-[#38BFFF] hover:bg-[#050817] cursor-pointer">
                    <Camera className="h-3.5 w-3.5" />
                    <span>Change Photo</span>
                    <input type="file" accept="image/*" onChange={handleFileChange} className="hidden" />
                  </label>
                </div>
              </div>

              <Input label="Full Name" value={name} onChange={(e) => setName(e.target.value)} />
              <Input label="Email Address" value={email} disabled helperText="Email is managed by your account." />

              <div className="flex justify-end pt-2">
                <Button type="submit" size="lg" loading={saving}>
                  Save Profile
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      {/* Android ProfileScreen Quick Links */}
      <Card>
        <CardContent className="divide-y divide-[#162B54]">
          {[
            { to: '/preferences', label: 'Things I Like', desc: 'Favorite activities, music, and foods', icon: Heart },
            { to: '/people', label: 'Important People', desc: 'Family members and trusted contacts', icon: Users },
            { to: '/family', label: 'Family Connection', desc: 'Approved caregivers and link requests', icon: Users },
            { to: '/settings', label: 'Settings', desc: 'Account, privacy, and app preferences', icon: Settings },
          ].map(({ to, label, desc, icon: Icon }) => (
            <Link
              key={to}
              to={to}
              className="flex items-center justify-between gap-4 py-3.5 px-2 rounded-xl hover:bg-[#111F3D] transition"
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
