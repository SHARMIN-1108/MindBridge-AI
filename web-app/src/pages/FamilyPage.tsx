import React, { useCallback, useEffect, useState } from 'react';
import { AlertCircle, Check, Link2, MessageSquareHeart, RefreshCw, Users, X } from 'lucide-react';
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
  Input,
} from '../components/ui';
import { useAuth } from '../hooks/useAuth';
import { useToast } from '../hooks/useToast';
import { ApiError, caregiverService } from '../services';

interface ConnectionItem {
  id: string;
  name: string;
  email: string;
  relationship: string;
  status: string;
  isApproved: boolean;
}

interface FamilyUpdate {
  id: string | number;
  title?: string;
  message?: string;
  content?: string;
  author?: string;
  created_at?: string;
}

export function FamilyPage({ updatesOnly = false }: { updatesOnly?: boolean }) {
  const { isCaregiver } = useAuth();
  const { showToast } = useToast();

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [connections, setConnections] = useState<ConnectionItem[]>([]);
  const [updates, setUpdates] = useState<FamilyUpdate[]>([]);

  const [patientEmail, setPatientEmail] = useState('');
  const [relationship, setRelationship] = useState('Family Caregiver');
  const [sendingLink, setSendingLink] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [connRes, updRes] = await Promise.all([
        updatesOnly ? Promise.resolve({ connections: [] }) : caregiverService.getConnections(),
        caregiverService.getFamilyUpdates(),
      ]);

      const cPayload = connRes as unknown as { connections?: ConnectionItem[] };
      setConnections(Array.isArray(cPayload.connections) ? cPayload.connections : []);

      const uPayload = updRes as unknown as { updates?: FamilyUpdate[]; data?: FamilyUpdate[] };
      setUpdates(Array.isArray(uPayload.updates) ? uPayload.updates : Array.isArray(uPayload.data) ? uPayload.data : []);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load family data.');
    } finally {
      setLoading(false);
    }
  }, [updatesOnly]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleStatusChange = async (id: string, status: 'Approved' | 'Rejected') => {
    try {
      await caregiverService.updateConnectionStatus({ connection_id: id, id, status });
      showToast({
        type: 'success',
        title: `Connection ${status}`,
        description: `The connection request was ${status.toLowerCase()}.`,
      });
      await loadData();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Action Failed',
        description: err instanceof ApiError ? err.message : 'Could not update connection.',
      });
    }
  };

  const handleRequestLink = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!patientEmail.trim()) return;
    setSendingLink(true);
    try {
      await caregiverService.requestLink({
        patient_email: patientEmail.trim(),
        relationship: relationship.trim() || 'Caregiver',
      });
      showToast({ type: 'success', title: 'Request Sent', description: 'Waiting for patient approval.' });
      setPatientEmail('');
      await loadData();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Request Failed',
        description: err instanceof ApiError ? err.message : 'Could not send link request.',
      });
    } finally {
      setSendingLink(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title={updatesOnly ? 'Family Updates' : 'Family Connections & Updates'}
        subtitle="Manage approved care partners and view shared family updates."
        actions={
          <Button variant="outline" size="sm" onClick={loadData} leftIcon={<RefreshCw className="h-4 w-4" />}>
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
            <Button variant="outline" size="sm" onClick={loadData}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {!updatesOnly && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <Card className={isCaregiver ? 'lg:col-span-7' : 'lg:col-span-12'}>
            <CardHeader>
              <div>
                <CardTitle>Care Connections</CardTitle>
                <CardDescription>Approve or review linked caregivers and family members.</CardDescription>
              </div>
              <Users className="h-5 w-5 text-[#38BFFF]" />
            </CardHeader>
            <CardContent className="space-y-3">
              {loading ? (
                <CardSkeleton lines={3} />
              ) : connections.length === 0 ? (
                <p className="text-sm text-[#B6C5E0]">No care connections yet.</p>
              ) : (
                connections.map((conn) => (
                  <div
                    key={conn.id}
                    className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 rounded-xl border border-[#162B54] bg-[#111F3D] p-4"
                  >
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-bold text-[#F1F5FF]">{conn.name}</span>
                        <Badge variant={conn.isApproved ? 'success' : conn.status === 'Pending' ? 'warning' : 'danger'}>
                          {conn.status}
                        </Badge>
                      </div>
                      <p className="text-xs text-[#B6C5E0] mt-0.5">
                        {conn.relationship} • {conn.email}
                      </p>
                    </div>
                    {!isCaregiver && conn.status === 'Pending' && (
                      <div className="flex items-center gap-2">
                        <Button size="sm" onClick={() => handleStatusChange(conn.id, 'Approved')} leftIcon={<Check className="h-3.5 w-3.5" />}>
                          Approve
                        </Button>
                        <Button size="sm" variant="danger" onClick={() => handleStatusChange(conn.id, 'Rejected')} leftIcon={<X className="h-3.5 w-3.5" />}>
                          Decline
                        </Button>
                      </div>
                    )}
                  </div>
                ))
              )}
            </CardContent>
          </Card>

          {isCaregiver && (
            <Card className="lg:col-span-5">
              <CardHeader>
                <div>
                  <CardTitle>Connect to Patient</CardTitle>
                  <CardDescription>Send a link request by email.</CardDescription>
                </div>
                <Link2 className="h-5 w-5 text-[#38BFFF]" />
              </CardHeader>
              <CardContent>
                <form onSubmit={handleRequestLink} className="space-y-4">
                  <Input
                    label="Patient Email"
                    type="email"
                    placeholder="patient@example.com"
                    value={patientEmail}
                    onChange={(e) => setPatientEmail(e.target.value)}
                  />
                  <Input
                    label="Relationship"
                    placeholder="e.g., Family Caregiver"
                    value={relationship}
                    onChange={(e) => setRelationship(e.target.value)}
                  />
                  <Button type="submit" fullWidth loading={sendingLink}>
                    Send Link Request
                  </Button>
                </form>
              </CardContent>
            </Card>
          )}
        </div>
      )}

      <Card>
        <CardHeader>
          <div>
            <CardTitle>Family Updates Feed</CardTitle>
            <CardDescription>Recent care updates and messages.</CardDescription>
          </div>
          <MessageSquareHeart className="h-5 w-5 text-[#38BFFF]" />
        </CardHeader>
        <CardContent>
          {loading ? (
            <CardSkeleton lines={3} />
          ) : updates.length === 0 ? (
            <p className="text-sm text-[#B6C5E0]">No family updates recorded yet.</p>
          ) : (
            <div className="space-y-3">
              {updates.map((upd) => (
                <div key={upd.id} className="rounded-xl border border-[#162B54] bg-[#111F3D] p-4">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-bold text-[#38BFFF]">{upd.author || upd.title || 'Family'}</span>
                    {upd.created_at && <span className="text-xs text-[#B6C5E0]">{upd.created_at}</span>}
                  </div>
                  <p className="mt-1 text-sm text-[#F1F5FF]">{upd.message || upd.content || upd.title}</p>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
