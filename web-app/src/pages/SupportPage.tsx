import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, Phone, RefreshCw, ShieldAlert } from 'lucide-react';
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
  ConfirmDialog,
  Textarea,
} from '../components/ui';
import { useToast } from '../hooks/useToast';
import { ApiError, wellbeingService } from '../services';

interface SupportContact {
  name?: string;
  relationship?: string;
  phone?: string;
  note?: string;
}

export function SupportPage() {
  const { showToast } = useToast();

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [contact, setContact] = useState<SupportContact | null>(null);

  const [confirmOpen, setConfirmOpen] = useState(false);
  const [note, setNote] = useState('Patient requested immediate assistance via MindBridge Web.');
  const [triggering, setTriggering] = useState(false);

  const loadSupport = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await wellbeingService.getSupportInfo()) as unknown as {
        contact?: SupportContact;
        emergencyContact?: SupportContact;
      };
      setContact(res.contact ?? res.emergencyContact ?? null);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load support contacts.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadSupport();
  }, [loadSupport]);

  const handleEmergency = async () => {
    setTriggering(true);
    try {
      const res = await wellbeingService.triggerEmergency({ message: note.trim() });
      showToast({
        type: 'success',
        title: 'Emergency Alert Sent',
        description: res.message || 'Your caregiver has been notified.',
      });
      setConfirmOpen(false);
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Alert Failed',
        description: err instanceof ApiError ? err.message : 'Could not send emergency alert.',
      });
    } finally {
      setTriggering(false);
    }
  };

  return (
    <div className="space-y-6 max-w-3xl">
      <PageHeader
        title="Support & Emergency SOS"
        subtitle="Reach your primary caregiver or send an immediate help alert."
        actions={
          <Button variant="outline" size="sm" onClick={loadSupport} leftIcon={<RefreshCw className="h-4 w-4" />}>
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
            <Button variant="outline" size="sm" onClick={loadSupport}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      <Card className="border-red-800/60 bg-red-950/50/70">
        <CardHeader>
          <div>
            <CardTitle className="text-red-100">Need Immediate Help?</CardTitle>
            <CardDescription className="text-red-200/80">
              Send an urgent alert notification to your linked caregiver right away.
            </CardDescription>
          </div>
          <ShieldAlert className="h-6 w-6 text-red-400" />
        </CardHeader>
        <CardContent className="space-y-4">
          <Textarea
            label="Optional Alert Message"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            rows={2}
          />
          <Button variant="danger" size="lg" onClick={() => setConfirmOpen(true)} leftIcon={<ShieldAlert className="h-5 w-5" />}>
            Send Emergency SOS Alert
          </Button>
        </CardContent>
      </Card>

      {loading ? (
        <CardSkeleton lines={2} />
      ) : (
        <Card>
          <CardHeader>
            <div>
              <CardTitle>Primary Emergency Contact</CardTitle>
              <CardDescription>Your trusted caregiver or family contact.</CardDescription>
            </div>
            {contact?.relationship && <Badge variant="mint">{contact.relationship}</Badge>}
          </CardHeader>
          <CardContent>
            {contact?.name || contact?.phone ? (
              <div className="space-y-2">
                <p className="text-base font-bold text-[#F1F5FF]">{contact.name || 'Care Contact'}</p>
                {contact.phone && (
                  <a
                    href={`tel:${contact.phone}`}
                    className="inline-flex items-center gap-2 rounded-xl bg-[#102B61] px-4 py-2 text-sm font-bold text-[#A5EFFF] hover:bg-[#183B80]"
                  >
                    <Phone className="h-4 w-4" />
                    <span>Call {contact.phone}</span>
                  </a>
                )}
                {contact.note && <p className="text-xs text-[#B6C5E0] pt-1">{contact.note}</p>}
              </div>
            ) : (
              <p className="text-sm text-[#B6C5E0]">No emergency contact phone number saved yet.</p>
            )}
          </CardContent>
        </Card>
      )}

      <ConfirmDialog
        open={confirmOpen}
        onClose={() => setConfirmOpen(false)}
        onConfirm={handleEmergency}
        title="Confirm Emergency Alert"
        message="This will immediately notify your linked caregiver that you need assistance."
        confirmLabel="Send SOS Now"
        variant="danger"
        loading={triggering}
      />
    </div>
  );
}
