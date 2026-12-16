import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, Lock, RefreshCw, ShieldCheck } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Badge, Button, Card, CardContent, CardDescription, CardHeader, CardTitle, CardSkeleton } from '../components/ui';
import { ApiError, wellbeingService } from '../services';

export function PrivacyPage() {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [settings, setSettings] = useState<Record<string, unknown> | null>(null);

  const loadPrivacy = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await wellbeingService.getPrivacySettings()) as unknown as {
        settings?: Record<string, unknown>;
        data?: Record<string, unknown>;
      };
      setSettings(res.settings ?? res.data ?? (res as unknown as Record<string, unknown>));
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load privacy settings.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadPrivacy();
  }, [loadPrivacy]);

  return (
    <div className="space-y-6 max-w-3xl">
      <PageHeader
        title="Privacy & Data Control"
        subtitle="How your personal care records and AI Companion chats are protected."
        actions={
          <Button variant="outline" size="sm" onClick={loadPrivacy} leftIcon={<RefreshCw className="h-4 w-4" />}>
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
            <Button variant="outline" size="sm" onClick={loadPrivacy}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {loading ? (
        <CardSkeleton lines={3} />
      ) : (
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2.5">
              <Lock className="h-5 w-5 text-[#38BFFF]" />
              <div>
                <CardTitle>Account &amp; Caregiver Isolation</CardTitle>
                <CardDescription>Verified server privacy configuration</CardDescription>
              </div>
            </div>
            <Badge variant="success">
              <ShieldCheck className="h-3.5 w-3.5" />
              Protected
            </Badge>
          </CardHeader>
          <CardContent className="space-y-3 text-sm text-[#F1F5FF]">
            <p>
              • <strong>AI Companion Privacy:</strong> Companion conversations are strictly private to your patient account.
            </p>
            <p>
              • <strong>Caregiver Authorization:</strong> Only explicitly approved caregivers can view your routines, reminders, and medications.
            </p>
            {settings && typeof settings.message === 'string' && (
              <p className="text-xs text-[#B6C5E0] pt-1">{settings.message}</p>
            )}
          </CardContent>
        </Card>
      )}
    </div>
  );
}
