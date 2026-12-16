import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  AlertCircle,
  Calendar,
  CheckCircle2,
  Link2,
  Pill,
  RefreshCw,
  UserCheck,
} from 'lucide-react';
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
  Column,
  DataTable,
  Input,
  Select,
  StatCard,
} from '../components/ui';
import { useAuth } from '../hooks/useAuth';
import { useToast } from '../hooks/useToast';
import { ApiError, caregiverService } from '../services';

interface ApprovedPatient {
  patientId: number;
  name: string;
  email: string;
  role: string;
  relationship: string;
}

interface OverviewMetrics {
  routinesTotal: number;
  routinesCompleted: number;
  routinesPending: number;
  routinesOverdue: number;
  remindersTotal: number;
  remindersCompleted: number;
  remindersPending: number;
  remindersOverdue: number;
  medicationsCount: number;
  medicationsTaken: number;
  medicationsMissed: number;
  appointmentsCount: number;
  appointmentsUpcoming: number;
  appointmentsCompleted: number;
  checkinStatus?: string;
  checkinTime?: string | null;
}

interface CaregiverOverviewPayload {
  hasApprovedPatient?: boolean;
  activePatientId?: number | null;
  approvedPatients?: ApprovedPatient[];
  overview?: {
    memberName?: string;
    relationship?: string;
    footerText?: string;
    recentMoments?: string[];
    checkinStatus?: string;
    checkinTime?: string | null;
    metrics?: OverviewMetrics;
  };
}

interface MedicationRow {
  id: string | number;
  name?: string;
  medication_name?: string;
  dosage?: string;
  schedule_time?: string;
  time?: string;
  status?: string;
}

interface AppointmentRow {
  id: string | number;
  title?: string;
  doctor_name?: string;
  appointment_date?: string;
  date?: string;
  appointment_time?: string;
  time?: string;
  status?: string;
}

export function CaregiverDashboardPage() {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedPatientId, setSelectedPatientId] = useState<number | null>(null);
  const [hasApprovedPatient, setHasApprovedPatient] = useState(false);
  const [approvedPatients, setApprovedPatients] = useState<ApprovedPatient[]>([]);
  const [overview, setOverview] = useState<CaregiverOverviewPayload['overview'] | null>(null);
  const [medications, setMedications] = useState<MedicationRow[]>([]);
  const [appointments, setAppointments] = useState<AppointmentRow[]>([]);

  const [linkEmail, setLinkEmail] = useState('');
  const [linkRelation, setLinkRelation] = useState('Family Caregiver');
  const [requestingLink, setRequestingLink] = useState(false);

  const loadDashboard = useCallback(async (patientIdParam?: number | null) => {
    setLoading(true);
    setError(null);
    try {
      const ovRes = (await caregiverService.getOverview(patientIdParam)) as unknown as CaregiverOverviewPayload;
      const hasLinked = Boolean(ovRes.hasApprovedPatient);
      setHasApprovedPatient(hasLinked);
      setApprovedPatients(Array.isArray(ovRes.approvedPatients) ? ovRes.approvedPatients : []);
      setOverview(ovRes.overview ?? null);

      const resolvedPatientId = ovRes.activePatientId ?? patientIdParam ?? null;
      if (resolvedPatientId) {
        setSelectedPatientId(resolvedPatientId);
      }

      if (hasLinked && resolvedPatientId) {
        const [medsRes, aptsRes] = await Promise.all([
          caregiverService.getMedications(resolvedPatientId),
          caregiverService.getAppointments(resolvedPatientId),
        ]);

        const mPayload = medsRes as unknown as { medications?: MedicationRow[]; data?: MedicationRow[] };
        setMedications(Array.isArray(mPayload.medications) ? mPayload.medications : Array.isArray(mPayload.data) ? mPayload.data : []);

        const aPayload = aptsRes as unknown as { appointments?: AppointmentRow[]; data?: AppointmentRow[] };
        setAppointments(Array.isArray(aPayload.appointments) ? aPayload.appointments : Array.isArray(aPayload.data) ? aPayload.data : []);
      } else {
        setMedications([]);
        setAppointments([]);
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load caregiver dashboard.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  const handlePatientChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    const nextId = Number(e.target.value);
    setSelectedPatientId(nextId);
    loadDashboard(nextId);
  };

  const handleRequestLink = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!linkEmail.trim()) {
      showToast({ type: 'warning', title: 'Email Required', description: 'Enter the patient email address.' });
      return;
    }
    setRequestingLink(true);
    try {
      const res = await caregiverService.requestLink({
        patient_email: linkEmail.trim(),
        relationship: linkRelation.trim() || 'Caregiver',
      });
      showToast({
        type: 'success',
        title: 'Link Request Sent',
        description: res.message || 'The patient can now approve your care connection.',
      });
      setLinkEmail('');
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Request Failed',
        description: err instanceof ApiError ? err.message : 'Could not send link request.',
      });
    } finally {
      setRequestingLink(false);
    }
  };

  const metrics = overview?.metrics;
  const chartItems = metrics
    ? [
        {
          label: 'Daily Routines',
          done: metrics.routinesCompleted,
          total: metrics.routinesTotal,
          extra: metrics.routinesOverdue > 0 ? `${metrics.routinesOverdue} overdue` : 'On track',
        },
        {
          label: 'Reminders',
          done: metrics.remindersCompleted,
          total: metrics.remindersTotal,
          extra: metrics.remindersOverdue > 0 ? `${metrics.remindersOverdue} overdue` : 'On track',
        },
        {
          label: 'Medications',
          done: metrics.medicationsTaken,
          total: metrics.medicationsCount,
          extra: metrics.medicationsMissed > 0 ? `${metrics.medicationsMissed} missed` : 'Monitored',
        },
        {
          label: 'Appointments',
          done: metrics.appointmentsCompleted,
          total: metrics.appointmentsCount,
          extra: `${metrics.appointmentsUpcoming} upcoming`,
        },
      ]
    : [];

  const medColumns: Column<MedicationRow>[] = [
    {
      key: 'name',
      header: 'Medication',
      render: (row) => <span className="font-bold">{row.name || row.medication_name || 'Medication'}</span>,
    },
    { key: 'dosage', header: 'Dosage', render: (row) => row.dosage || '—' },
    {
      key: 'time',
      header: 'Schedule',
      render: (row) => <span className="tabular-nums">{row.schedule_time || row.time || '—'}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => {
        const st = row.status || 'Scheduled';
        return (
          <Badge variant={st.toLowerCase() === 'taken' ? 'success' : st.toLowerCase() === 'missed' ? 'danger' : 'mint'}>
            {st}
          </Badge>
        );
      },
    },
  ];

  const aptColumns: Column<AppointmentRow>[] = [
    {
      key: 'title',
      header: 'Appointment',
      render: (row) => <span className="font-bold">{row.title || row.doctor_name || 'Appointment'}</span>,
    },
    {
      key: 'date',
      header: 'Date & Time',
      render: (row) => (
        <span className="tabular-nums">
          {row.appointment_date || row.date || '—'} {row.appointment_time || row.time || ''}
        </span>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => (
        <Badge variant={(row.status || '').toLowerCase() === 'completed' ? 'success' : 'mint'}>
          {row.status || 'Upcoming'}
        </Badge>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Caregiver Dashboard"
        subtitle={`Care coordination overview for ${user?.name ?? 'Caregiver'}`}
        actions={
          <>
            {approvedPatients.length > 0 && (
              <Select
                aria-label="Select patient"
                value={selectedPatientId ?? ''}
                onChange={handlePatientChange}
                className="h-9 min-w-[200px]"
              >
                {approvedPatients.map((p) => (
                  <option key={p.patientId} value={p.patientId}>
                    {p.name} ({p.relationship})
                  </option>
                ))}
              </Select>
            )}
            <Button
              variant="outline"
              size="sm"
              onClick={() => loadDashboard(selectedPatientId)}
              leftIcon={<RefreshCw className="h-4 w-4" />}
            >
              Refresh
            </Button>
          </>
        }
      />

      {error && (
        <Card className="border-red-800/60 bg-red-950/50">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-start gap-2.5 text-red-200">
              <AlertCircle className="h-5 w-5 shrink-0 mt-0.5 text-red-400" />
              <div>
                <p className="font-bold text-sm">Could not load caregiver overview</p>
                <p className="text-xs mt-0.5">{error}</p>
              </div>
            </div>
            <Button variant="outline" size="sm" onClick={() => loadDashboard(selectedPatientId)}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <CardSkeleton lines={1} />
          <CardSkeleton lines={1} />
          <CardSkeleton lines={1} />
          <CardSkeleton lines={1} />
        </div>
      ) : !hasApprovedPatient ? (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <Card className="lg:col-span-7" variant="mint">
            <CardHeader>
              <div>
                <CardTitle>No Approved Patient Linked Yet</CardTitle>
                <CardDescription>
                  Connect your caregiver account with a patient account to monitor routines, medications, and check-ins.
                </CardDescription>
              </div>
              <UserCheck className="h-6 w-6 text-[#38BFFF]" />
            </CardHeader>
            <CardContent>
              <p className="text-sm text-[#F1F5FF]/85">
                {overview?.footerText ||
                  'Send a link request using the patient email address. Once the patient approves, their live care data appears here.'}
              </p>
            </CardContent>
          </Card>

          <Card className="lg:col-span-5">
            <CardHeader>
              <div>
                <CardTitle>Request Patient Link</CardTitle>
                <CardDescription>Send a care connection request by email.</CardDescription>
              </div>
              <Link2 className="h-5 w-5 text-[#38BFFF]" />
            </CardHeader>
            <CardContent>
              <form onSubmit={handleRequestLink} className="space-y-4">
                <Input
                  label="Patient Email"
                  type="email"
                  placeholder="patient@example.com"
                  value={linkEmail}
                  onChange={(e) => setLinkEmail(e.target.value)}
                />
                <Input
                  label="Relationship"
                  placeholder="e.g., Daughter, Spouse, Nurse"
                  value={linkRelation}
                  onChange={(e) => setLinkRelation(e.target.value)}
                />
                <Button type="submit" fullWidth loading={requestingLink}>
                  Send Link Request
                </Button>
              </form>
            </CardContent>
          </Card>
        </div>
      ) : (
        <>
          {/* Stat Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <StatCard
              label="Routines Today"
              value={`${metrics?.routinesCompleted ?? 0} / ${metrics?.routinesTotal ?? 0}`}
              hint={metrics?.routinesOverdue ? `${metrics.routinesOverdue} overdue` : `${metrics?.routinesPending ?? 0} pending`}
              icon={<CheckCircle2 className="h-5 w-5" />}
            />
            <StatCard
              label="Reminders"
              value={`${metrics?.remindersCompleted ?? 0} / ${metrics?.remindersTotal ?? 0}`}
              hint={metrics?.remindersOverdue ? `${metrics.remindersOverdue} overdue` : `${metrics?.remindersPending ?? 0} pending`}
              icon={<Activity className="h-5 w-5" />}
              variant="mint"
            />
            <StatCard
              label="Medications"
              value={`${metrics?.medicationsTaken ?? 0} / ${metrics?.medicationsCount ?? 0}`}
              hint={metrics?.medicationsMissed ? `${metrics.medicationsMissed} missed` : 'Active prescriptions'}
              icon={<Pill className="h-5 w-5" />}
            />
            <StatCard
              label="Appointments"
              value={metrics?.appointmentsUpcoming ?? 0}
              hint={`${metrics?.appointmentsCount ?? 0} total logged`}
              icon={<Calendar className="h-5 w-5" />}
            />
          </div>

          {/* Adherence Chart + Recent Moments */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            <Card className="lg:col-span-7">
              <CardHeader>
                <div>
                  <CardTitle>Care Adherence Summary</CardTitle>
                  <CardDescription>
                    Live completion rates for {overview?.memberName ?? 'Patient'} ({overview?.relationship ?? 'Patient'})
                  </CardDescription>
                </div>
                <Badge variant="mint">{overview?.checkinStatus || 'No check-in today'}</Badge>
              </CardHeader>
              <CardContent className="space-y-4">
                {chartItems.map((item) => {
                  const pct = item.total > 0 ? Math.round((item.done / item.total) * 100) : 0;
                  return (
                    <div key={item.label} className="space-y-1.5">
                      <div className="flex items-center justify-between text-xs font-semibold">
                        <span className="text-[#F1F5FF]">{item.label}</span>
                        <span className="text-[#B6C5E0] tabular-nums">
                          {item.done} / {item.total} ({pct}%) • {item.extra}
                        </span>
                      </div>
                      <div className="h-3 w-full rounded-full bg-[#050817] overflow-hidden">
                        <div
                          className="h-full rounded-full bg-[#147BFF] transition-all duration-300"
                          style={{ width: `${pct}%` }}
                        />
                      </div>
                    </div>
                  );
                })}
              </CardContent>
            </Card>

            <Card className="lg:col-span-5">
              <CardHeader>
                <div>
                  <CardTitle>Recent Activity</CardTitle>
                  <CardDescription>Latest care milestones and alerts.</CardDescription>
                </div>
              </CardHeader>
              <CardContent>
                {overview?.recentMoments && overview.recentMoments.length > 0 ? (
                  <ul className="space-y-2.5 text-sm">
                    {overview.recentMoments.slice(0, 6).map((moment, idx) => (
                      <li key={idx} className="rounded-xl bg-[#050817] px-3.5 py-2.5 text-[#F1F5FF]">
                        {moment}
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p className="text-sm text-[#B6C5E0]">No recent activity recorded today.</p>
                )}
              </CardContent>
            </Card>
          </div>

          {/* Medications & Appointments Tables */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="text-lg font-bold text-[#F1F5FF]">Medications</h2>
                <Link to="/caregiver/medications" className="text-xs font-bold text-[#38BFFF] hover:underline">
                  Manage Medications
                </Link>
              </div>
              <DataTable
                data={medications.slice(0, 5)}
                columns={medColumns}
                keyExtractor={(row) => row.id}
                emptyTitle="No medications logged"
                emptyDescription="Add patient medications in the Medications page."
              />
            </div>

            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="text-lg font-bold text-[#F1F5FF]">Appointments</h2>
                <Link to="/caregiver/appointments" className="text-xs font-bold text-[#38BFFF] hover:underline">
                  View All
                </Link>
              </div>
              <DataTable
                data={appointments.slice(0, 5)}
                columns={aptColumns}
                keyExtractor={(row) => row.id}
                emptyTitle="No appointments scheduled"
                emptyDescription="Appointments added to the schedule will appear here."
              />
            </div>
          </div>
        </>
      )}
    </div>
  );
}
