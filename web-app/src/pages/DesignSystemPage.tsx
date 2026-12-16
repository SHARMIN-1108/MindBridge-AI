import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Bell, Calendar, HeartHandshake, Pill, Search, ShieldCheck } from 'lucide-react';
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
  ConfirmDialog,
  DataTable,
  Input,
  Select,
  StatCard,
  Textarea,
} from '../components/ui';
import { useToast } from '../hooks/useToast';

interface SampleMedication {
  id: number;
  name: string;
  dosage: string;
  schedule: string;
  status: 'Taken' | 'Upcoming';
}

const SAMPLE_DATA: SampleMedication[] = [
  { id: 1, name: 'Donepezil', dosage: '5 mg', schedule: '08:00 AM', status: 'Taken' },
  { id: 2, name: 'Vitamin D3', dosage: '1000 IU', schedule: '01:00 PM', status: 'Upcoming' },
  { id: 3, name: 'Memantine', dosage: '10 mg', schedule: '08:00 PM', status: 'Upcoming' },
];

export function DesignSystemPage() {
  const [dialogOpen, setDialogOpen] = useState(false);
  const [loadingTable, setLoadingTable] = useState(false);
  const { showToast } = useToast();

  const columns: Column<SampleMedication>[] = [
    { key: 'name', header: 'Medication', render: (row) => <span className="font-bold">{row.name}</span> },
    { key: 'dosage', header: 'Dosage', render: (row) => row.dosage },
    { key: 'schedule', header: 'Time', render: (row) => <span className="tabular-nums">{row.schedule}</span> },
    {
      key: 'status',
      header: 'Status',
      render: (row) => (
        <Badge variant={row.status === 'Taken' ? 'success' : 'mint'}>{row.status}</Badge>
      ),
    },
  ];

  return (
    <div className="min-h-screen bg-[#050817] px-4 py-8 sm:px-6 lg:px-8">
      <div className="max-w-6xl mx-auto space-y-8">
        <PageHeader
          title="MindBridge Design System"
          subtitle="Reusable UI components, color tokens, typography, and responsive layouts."
          actions={
            <Link to="/">
              <Button variant="outline" leftIcon={<ArrowLeft className="h-4 w-4" />}>
                Back to Welcome
              </Button>
            </Link>
          }
        />

        {/* Stat Cards */}
        <section className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <StatCard label="Today's Routines" value="6 / 8" hint="2 remaining" icon={<Calendar className="h-5 w-5" />} />
          <StatCard label="Medications" value="100%" hint="Morning doses taken" icon={<Pill className="h-5 w-5" />} variant="mint" />
          <StatCard label="Alerts" value="0" hint="All clear" icon={<Bell className="h-5 w-5" />} />
          <StatCard label="Safety Status" value="Active" hint="Caregiver linked" icon={<ShieldCheck className="h-5 w-5" />} />
        </section>

        {/* Buttons & Badges */}
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <Card>
            <CardHeader>
              <div>
                <CardTitle>Buttons &amp; Badges</CardTitle>
                <CardDescription>High-contrast accessible actions and semantic tags.</CardDescription>
              </div>
              <HeartHandshake className="h-5 w-5 text-[#38BFFF]" />
            </CardHeader>
            <CardContent className="space-y-5">
              <div className="flex flex-wrap gap-2.5">
                <Button variant="primary">Primary</Button>
                <Button variant="secondary">Secondary</Button>
                <Button variant="outline">Outline</Button>
                <Button variant="ghost">Ghost</Button>
                <Button variant="danger">Danger</Button>
                <Button loading>Saving</Button>
              </div>
              <div className="flex flex-wrap gap-2">
                <Badge variant="teal">Teal</Badge>
                <Badge variant="mint">Mint</Badge>
                <Badge variant="success">Completed</Badge>
                <Badge variant="warning">Pending</Badge>
                <Badge variant="danger">Urgent</Badge>
                <Badge variant="neutral">Neutral</Badge>
              </div>
            </CardContent>
          </Card>

          {/* Form Controls */}
          <Card>
            <CardHeader>
              <div>
                <CardTitle>Form Inputs</CardTitle>
                <CardDescription>Inputs, selects, and textareas with clear focus states.</CardDescription>
              </div>
            </CardHeader>
            <CardContent className="space-y-4">
              <Input label="Search" placeholder="Search memories or reminders..." leftIcon={<Search className="h-4 w-4" />} />
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Select label="Role">
                  <option value="patient">Patient</option>
                  <option value="caregiver">Caregiver</option>
                  <option value="family">Family</option>
                </Select>
                <Input label="Time" type="time" defaultValue="09:00" />
              </div>
              <Textarea label="Care Note" placeholder="Add a short note for today..." rows={2} />
            </CardContent>
          </Card>
        </div>

        {/* Table & Skeletons */}
        <section className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="text-lg font-bold text-[#F1F5FF]">Data Table &amp; Loading Skeletons</h2>
            <div className="flex flex-wrap gap-2">
              <Button variant="outline" size="sm" onClick={() => setLoadingTable((v) => !v)}>
                {loadingTable ? 'Show Table' : 'Preview Skeleton'}
              </Button>
              <Button variant="secondary" size="sm" onClick={() => setDialogOpen(true)}>
                Open Dialog
              </Button>
              <Button
                size="sm"
                onClick={() =>
                  showToast({
                    type: 'success',
                    title: 'Reminder Saved',
                    description: 'Morning medication reminder updated.',
                  })
                }
              >
                Trigger Toast
              </Button>
            </div>
          </div>

          <DataTable
            data={SAMPLE_DATA}
            columns={columns}
            keyExtractor={(row) => row.id}
            loading={loadingTable}
          />

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <CardSkeleton lines={2} />
            <CardSkeleton lines={2} />
          </div>
        </section>

        <ConfirmDialog
          open={dialogOpen}
          onClose={() => setDialogOpen(false)}
          onConfirm={() => {
            setDialogOpen(false);
            showToast({ type: 'info', title: 'Confirmed', description: 'Dialog action confirmed.' });
          }}
          title="Confirm Action"
          message="This reusable confirmation dialog handles Escape key, backdrop clicks, and accessible focus."
          confirmLabel="Continue"
        />
      </div>
    </div>
  );
}
