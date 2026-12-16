import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, RefreshCw } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Badge, Button, Card, Column, DataTable } from '../components/ui';
import { ApiError, caregiverService } from '../services';

interface AppointmentItem {
  id: string | number;
  title?: string;
  doctor_name?: string;
  date?: string;
  appointment_date?: string;
  time?: string;
  appointment_time?: string;
  status?: string;
  notes?: string;
}

export function AppointmentsPage() {
  const [appointments, setAppointments] = useState<AppointmentItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadAppointments = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await caregiverService.getAppointments()) as unknown as {
        appointments?: AppointmentItem[];
      };
      setAppointments(Array.isArray(res.appointments) ? res.appointments : []);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load appointments.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAppointments();
  }, [loadAppointments]);

  const columns: Column<AppointmentItem>[] = [
    {
      key: 'title',
      header: 'Appointment',
      render: (row) => (
        <div>
          <p className="font-bold text-[#F1F5FF]">{row.title || row.doctor_name || 'Care Appointment'}</p>
          {row.notes && <p className="text-xs text-[#B6C5E0]">{row.notes}</p>}
        </div>
      ),
    },
    {
      key: 'date',
      header: 'Date',
      render: (row) => <span className="tabular-nums">{row.date || row.appointment_date || '—'}</span>,
    },
    {
      key: 'time',
      header: 'Time',
      render: (row) => <span className="tabular-nums">{row.time || row.appointment_time || '—'}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => {
        const st = row.status || 'Upcoming';
        return <Badge variant={st.toLowerCase() === 'completed' ? 'success' : 'mint'}>{st}</Badge>;
      },
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Care Appointments"
        subtitle="Upcoming and completed medical or therapy visits."
        actions={
          <Button variant="outline" size="sm" onClick={loadAppointments} leftIcon={<RefreshCw className="h-4 w-4" />}>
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
            <Button variant="outline" size="sm" onClick={loadAppointments}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      <DataTable
        data={appointments}
        columns={columns}
        keyExtractor={(row) => row.id}
        loading={loading}
        emptyTitle="No appointments found"
        emptyDescription="Appointments added as reminders or routines will appear here automatically."
      />
    </div>
  );
}
