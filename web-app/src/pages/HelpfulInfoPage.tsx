import React, { useCallback, useEffect, useState } from 'react';
import { AlertCircle, RefreshCw } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Button, Card, CardContent, CardSkeleton, Input, Textarea } from '../components/ui';
import { useToast } from '../hooks/useToast';
import { ApiError, wellbeingService } from '../services';

export function HelpfulInfoPage() {
  const { showToast } = useToast();

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const [pleaseCallMe, setPleaseCallMe] = useState('');
  const [caregiverContact, setCaregiverContact] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [communicationStyle, setCommunicationStyle] = useState('');
  const [importantNotes, setImportantNotes] = useState('');

  const loadInfo = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await wellbeingService.getHelpfulInfo()) as unknown as {
        info?: {
          pleaseCallMe?: string;
          caregiverContact?: string;
          phoneNumber?: string;
          communicationStyle?: string;
          importantNotes?: string;
        };
      };
      if (res.info) {
        setPleaseCallMe(res.info.pleaseCallMe || '');
        setCaregiverContact(res.info.caregiverContact || '');
        setPhoneNumber(res.info.phoneNumber || '');
        setCommunicationStyle(res.info.communicationStyle || '');
        setImportantNotes(res.info.importantNotes || '');
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load helpful information.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadInfo();
  }, [loadInfo]);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await wellbeingService.saveHelpfulInfo({
        pleaseCallMe,
        caregiverContact,
        phoneNumber,
        communicationStyle,
        importantNotes,
      });
      showToast({ type: 'success', title: 'Information Saved', description: 'Your helpful information is updated.' });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        description: err instanceof ApiError ? err.message : 'Could not save information.',
      });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6 max-w-3xl">
      <PageHeader
        title="Helpful Information"
        subtitle="Key details about how you prefer to be addressed and supported."
        actions={
          <Button variant="outline" size="sm" onClick={loadInfo} leftIcon={<RefreshCw className="h-4 w-4" />}>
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
            <Button variant="outline" size="sm" onClick={loadInfo}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {loading ? (
        <CardSkeleton lines={5} />
      ) : (
        <Card>
          <CardContent>
            <form onSubmit={handleSave} className="space-y-4">
              <Input label="Please Call Me" placeholder="Preferred name" value={pleaseCallMe} onChange={(e) => setPleaseCallMe(e.target.value)} />
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input label="Primary Caregiver" placeholder="Caregiver name" value={caregiverContact} onChange={(e) => setCaregiverContact(e.target.value)} />
                <Input label="Caregiver Phone" placeholder="Phone number" value={phoneNumber} onChange={(e) => setPhoneNumber(e.target.value)} />
              </div>
              <Input label="Communication Style" placeholder="e.g., Calm pace, short sentences" value={communicationStyle} onChange={(e) => setCommunicationStyle(e.target.value)} />
              <Textarea label="Important Notes" placeholder="Allergies, routines, or comfort notes..." value={importantNotes} onChange={(e) => setImportantNotes(e.target.value)} rows={3} />
              <div className="flex justify-end pt-2">
                <Button type="submit" size="lg" loading={saving}>
                  Save Information
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}
    </div>
  );
}
