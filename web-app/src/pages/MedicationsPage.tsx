import React, { useCallback, useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, Plus, RefreshCw, Trash2 } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import {
  Badge,
  Button,
  Card,
  Column,
  ConfirmDialog,
  DataTable,
  Dialog,
  Input,
  Textarea,
} from '../components/ui';
import { useToast } from '../hooks/useToast';
import { ApiError, caregiverService } from '../services';

interface MedicationItem {
  id: string | number;
  name?: string;
  medicine_name?: string;
  dosage?: string;
  frequency?: string;
  time?: string;
  medicine_time?: string;
  status?: string;
}

export function MedicationsPage() {
  const { showToast } = useToast();

  const [medications, setMedications] = useState<MedicationItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [addOpen, setAddOpen] = useState(false);
  const [name, setName] = useState('');
  const [dosage, setDosage] = useState('');
  const [frequency, setFrequency] = useState('Once daily');
  const [time, setTime] = useState('08:00');
  const [notes, setNotes] = useState('');
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<MedicationItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const loadMedications = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await caregiverService.getMedications()) as unknown as {
        medications?: MedicationItem[];
      };
      setMedications(Array.isArray(res.medications) ? res.medications : []);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load medications.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadMedications();
  }, [loadMedications]);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      showToast({ type: 'warning', title: 'Name Required', description: 'Enter medication name.' });
      return;
    }
    setSaving(true);
    try {
      await caregiverService.addMedication({
        medicine_name: name.trim(),
        name: name.trim(),
        dosage: dosage.trim(),
        frequency: frequency.trim(),
        medicine_time: time,
        time,
        notes: notes.trim(),
      });
      showToast({ type: 'success', title: 'Medication Added', description: name.trim() });
      setAddOpen(false);
      setName('');
      setDosage('');
      setNotes('');
      await loadMedications();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        description: err instanceof ApiError ? err.message : 'Could not add medication.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleRecordDose = async (med: MedicationItem) => {
    try {
      await caregiverService.recordDose({ medication_id: med.id, id: med.id, status: 'Taken' });
      showToast({
        type: 'success',
        title: 'Dose Recorded',
        description: `${med.name || med.medicine_name} marked taken.`,
      });
      await loadMedications();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Record Failed',
        description: err instanceof ApiError ? err.message : 'Could not record dose.',
      });
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await caregiverService.deleteMedication({ id: deleteTarget.id });
      showToast({
        type: 'success',
        title: 'Medication Removed',
        description: deleteTarget.name || deleteTarget.medicine_name || 'Medication',
      });
      setDeleteTarget(null);
      await loadMedications();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        description: err instanceof ApiError ? err.message : 'Could not remove medication.',
      });
    } finally {
      setDeleting(false);
    }
  };

  const columns: Column<MedicationItem>[] = [
    {
      key: 'name',
      header: 'Medication',
      render: (row) => <span className="font-bold">{row.name || row.medicine_name || 'Medication'}</span>,
    },
    { key: 'dosage', header: 'Dosage', render: (row) => row.dosage || '—' },
    { key: 'frequency', header: 'Frequency', render: (row) => row.frequency || 'Daily' },
    {
      key: 'time',
      header: 'Time',
      render: (row) => <span className="tabular-nums">{row.time || row.medicine_time || '—'}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => {
        const st = row.status || 'Active';
        return (
          <Badge variant={st.toLowerCase() === 'taken' ? 'success' : st.toLowerCase() === 'missed' ? 'danger' : 'mint'}>
            {st}
          </Badge>
        );
      },
    },
    {
      key: 'actions',
      header: 'Actions',
      className: 'text-right',
      render: (row) => (
        <div className="inline-flex items-center gap-2">
          <Button size="sm" variant="secondary" onClick={() => handleRecordDose(row)} leftIcon={<CheckCircle2 className="h-3.5 w-3.5" />}>
            Log Dose
          </Button>
          <button
            type="button"
            onClick={() => setDeleteTarget(row)}
            aria-label="Delete medication"
            className="rounded-lg p-1.5 text-red-400 hover:bg-red-950/50 cursor-pointer"
          >
            <Trash2 className="h-4 w-4" />
          </button>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Medications & Dose Tracking"
        subtitle="Manage patient prescriptions and record taken doses."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={loadMedications} leftIcon={<RefreshCw className="h-4 w-4" />}>
              Refresh
            </Button>
            <Button size="sm" onClick={() => setAddOpen(true)} leftIcon={<Plus className="h-4 w-4" />}>
              Add Medication
            </Button>
          </>
        }
      />

      {error && (
        <Card className="border-red-800/60 bg-red-950/50">
          <div className="flex items-center justify-between gap-3 text-red-200 text-sm">
            <div className="flex items-center gap-2">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
            <Button variant="outline" size="sm" onClick={loadMedications}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      <DataTable
        data={medications}
        columns={columns}
        keyExtractor={(row) => row.id}
        loading={loading}
        emptyTitle="No medications tracked"
        emptyDescription="Add a medication to start tracking adherence."
      />

      <Dialog open={addOpen} onClose={() => setAddOpen(false)} title="Add Medication">
        <form onSubmit={handleAdd} className="space-y-4">
          <Input label="Medication Name" placeholder="e.g., Donepezil" value={name} onChange={(e) => setName(e.target.value)} />
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Input label="Dosage" placeholder="e.g., 5 mg" value={dosage} onChange={(e) => setDosage(e.target.value)} />
            <Input label="Frequency" placeholder="Once daily" value={frequency} onChange={(e) => setFrequency(e.target.value)} />
            <Input label="Time" type="time" value={time} onChange={(e) => setTime(e.target.value)} />
          </div>
          <Textarea label="Notes" placeholder="Take with food..." value={notes} onChange={(e) => setNotes(e.target.value)} rows={2} />
          <div className="flex justify-end gap-2.5 pt-2">
            <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              Save Medication
            </Button>
          </div>
        </form>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        title="Remove Medication"
        message={`Remove "${deleteTarget?.name || deleteTarget?.medicine_name || 'this medication'}"?`}
        confirmLabel="Remove"
        variant="danger"
        loading={deleting}
      />
    </div>
  );
}
