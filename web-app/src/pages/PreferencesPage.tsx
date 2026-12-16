import React, { useCallback, useEffect, useState } from 'react';
import { AlertCircle, RefreshCw } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Button, Card, CardContent, CardSkeleton, Input, Textarea } from '../components/ui';
import { useToast } from '../hooks/useToast';
import { ApiError, wellbeingService } from '../services';

export function PreferencesPage() {
  const { showToast } = useToast();

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const [activities, setActivities] = useState('');
  const [music, setMusic] = useState('');
  const [foods, setFoods] = useState('');
  const [hobbies, setHobbies] = useState('');
  const [places, setPlaces] = useState('');
  const [topics, setTopics] = useState('');

  const loadPrefs = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await wellbeingService.getPreferences()) as unknown as {
        preferences?: Record<string, string | null> | null;
      };
      const p = res.preferences;
      if (p) {
        setActivities(p.favorite_activities || '');
        setMusic(p.favorite_music || '');
        setFoods(p.favorite_foods || '');
        setHobbies(p.hobbies || '');
        setPlaces(p.familiar_places || '');
        setTopics(p.conversation_topics || '');
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load preferences.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadPrefs();
  }, [loadPrefs]);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await wellbeingService.savePreferences({
        favorite_activities: activities,
        favorite_music: music,
        favorite_foods: foods,
        hobbies,
        familiar_places: places,
        conversation_topics: topics,
      });
      showToast({ type: 'success', title: 'Preferences Saved', description: 'Your personal preferences are updated.' });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        description: err instanceof ApiError ? err.message : 'Could not save preferences.',
      });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6 max-w-3xl">
      <PageHeader
        title="Things I Like"
        subtitle="Personalize your favorite activities, music, foods, and conversation topics."
        actions={
          <Button variant="outline" size="sm" onClick={loadPrefs} leftIcon={<RefreshCw className="h-4 w-4" />}>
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
            <Button variant="outline" size="sm" onClick={loadPrefs}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {loading ? (
        <CardSkeleton lines={6} />
      ) : (
        <Card>
          <CardContent>
            <form onSubmit={handleSave} className="space-y-4">
              <Input label="Favorite Activities" placeholder="e.g., Morning walk, gardening" value={activities} onChange={(e) => setActivities(e.target.value)} />
              <Input label="Favorite Music" placeholder="e.g., Classical, familiar songs" value={music} onChange={(e) => setMusic(e.target.value)} />
              <Input label="Favorite Foods & Drinks" placeholder="e.g., Warm tea, apple pie" value={foods} onChange={(e) => setFoods(e.target.value)} />
              <Input label="Hobbies" placeholder="e.g., Reading, knitting" value={hobbies} onChange={(e) => setHobbies(e.target.value)} />
              <Input label="Familiar Places" placeholder="e.g., Home, Riverside Park" value={places} onChange={(e) => setPlaces(e.target.value)} />
              <Textarea label="Favorite Conversation Topics" placeholder="e.g., Family stories, nature, travel" value={topics} onChange={(e) => setTopics(e.target.value)} rows={2} />
              <div className="flex justify-end pt-2">
                <Button type="submit" size="lg" loading={saving}>
                  Save Preferences
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}
    </div>
  );
}
