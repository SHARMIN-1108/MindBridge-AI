import React, { useCallback, useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, RefreshCw } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
  CardSkeleton,
  Textarea,
} from '../components/ui';
import { useToast } from '../hooks/useToast';
import { ApiError, wellbeingService } from '../services';

interface MoodOption {
  id: string;
  title: string;
  icon: string;
}

export function DailyCheckInPage() {
  const { showToast } = useToast();

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [moods, setMoods] = useState<MoodOption[]>([]);
  const [selectedMoodId, setSelectedMoodId] = useState('');
  const [note, setNote] = useState('');
  const [hasCheckInToday, setHasCheckInToday] = useState(false);
  const [saving, setSaving] = useState(false);

  const loadCheckIn = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await wellbeingService.getDailyCheckIn()) as unknown as {
        hasCheckInToday?: boolean;
        moods?: MoodOption[];
        selectedMoodId?: string;
        noteText?: string;
      };
      setHasCheckInToday(Boolean(res.hasCheckInToday));
      setMoods(Array.isArray(res.moods) ? res.moods : []);
      setSelectedMoodId(res.selectedMoodId ?? '');
      setNote(res.noteText ?? '');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load daily check-in.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadCheckIn();
  }, [loadCheckIn]);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedMoodId) {
      showToast({ type: 'warning', title: 'Select a Mood', description: 'Please choose how you feel today.' });
      return;
    }
    const chosen = moods.find((m) => m.id === selectedMoodId);
    setSaving(true);
    try {
      await wellbeingService.saveDailyCheckIn({
        mood_id: selectedMoodId,
        mood_name: chosen?.title ?? '',
        mood_icon: chosen?.icon ?? '',
        note: note.trim(),
      });
      setHasCheckInToday(true);
      showToast({ type: 'success', title: 'Daily Check-In Saved', description: 'Thank you for checking in today.' });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        description: err instanceof ApiError ? err.message : 'Could not save check-in.',
      });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6 max-w-3xl">
      <PageHeader
        title="Daily Check-In"
        subtitle="Share how you are feeling today so you and your caregivers can stay in sync."
        actions={
          <Button variant="outline" size="sm" onClick={loadCheckIn} leftIcon={<RefreshCw className="h-4 w-4" />}>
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
            <Button variant="outline" size="sm" onClick={loadCheckIn}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {loading ? (
        <CardSkeleton lines={4} />
      ) : (
        <Card>
          <CardHeader>
            <div>
              <CardTitle>How are you feeling right now?</CardTitle>
              <CardDescription>Select the option that best matches your mood today.</CardDescription>
            </div>
            {hasCheckInToday && (
              <Badge variant="success">
                <CheckCircle2 className="h-3.5 w-3.5" />
                Checked In Today
              </Badge>
            )}
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSave} className="space-y-6">
              <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
                {moods.map((mood) => {
                  const active = selectedMoodId === mood.id;
                  return (
                    <button
                      key={mood.id}
                      type="button"
                      onClick={() => setSelectedMoodId(mood.id)}
                      className={`flex flex-col items-center justify-center rounded-2xl border-2 p-4 transition cursor-pointer ${
                        active
                          ? 'border-[#38BFFF] bg-[#102B61] text-[#A5EFFF] shadow-xs'
                          : 'border-[#1E3A6E] bg-[#0D1730] text-[#F1F5FF] hover:bg-[#050817]'
                      }`}
                    >
                      <span className="text-3xl mb-2">{mood.icon}</span>
                      <span className="text-sm font-bold">{mood.title}</span>
                    </button>
                  );
                })}
              </div>

              <Textarea
                label="Journal Note (Optional)"
                placeholder="Write anything on your mind today..."
                value={note}
                onChange={(e) => setNote(e.target.value)}
                rows={4}
              />

              <div className="flex justify-end">
                <Button type="submit" size="lg" loading={saving}>
                  {hasCheckInToday ? 'Update Today’s Check-In' : 'Save Check-In'}
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}
    </div>
  );
}
