import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  Calendar,
  CheckCircle2,
  Circle,
  Plus,
  RefreshCw,
  Search,
  Trash2,
} from 'lucide-react';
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
  Select,
  Textarea,
} from '../components/ui';
import { useDebouncedValue } from '../hooks/useDebouncedValue';
import { useToast } from '../hooks/useToast';
import { ApiError, scheduleService } from '../services';

interface ScheduleItem {
  id: string;
  time: string;
  title: string;
  period: 'MORNING' | 'AFTERNOON' | 'EVENING' | string;
  isCompleted: boolean;
  status: string;
  completedAt?: string | null;
  subtitle?: string | null;
}

export function SchedulePage() {
  const { showToast } = useToast();

  const [selectedDate, setSelectedDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [periodFilter, setPeriodFilter] = useState<string>('ALL');
  const [search, setSearch] = useState('');
  const [items, setItems] = useState<ScheduleItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [addOpen, setAddOpen] = useState(false);
  const [title, setTitle] = useState('');
  const [time, setTime] = useState('08:30');
  const [period, setPeriod] = useState<'MORNING' | 'AFTERNOON' | 'EVENING'>('MORNING');
  const [subtitle, setSubtitle] = useState('');
  const [saving, setSaving] = useState(false);

  const [togglingId, setTogglingId] = useState<string | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<ScheduleItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const loadSchedule = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await scheduleService.getSchedule({ date: selectedDate })) as unknown as {
        items?: ScheduleItem[];
      };
      setItems(Array.isArray(res.items) ? res.items : []);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load schedule.');
    } finally {
      setLoading(false);
    }
  }, [selectedDate]);

  useEffect(() => {
    loadSchedule();
  }, [loadSchedule]);

  const debouncedSearch = useDebouncedValue(search, 220);

  const filteredItems = useMemo(() => {
    const q = debouncedSearch.trim().toLowerCase();
    return items.filter((item) => {
      if (periodFilter !== 'ALL' && item.period !== periodFilter) return false;
      if (q && !item.title.toLowerCase().includes(q) && !(item.subtitle || '').toLowerCase().includes(q)) {
        return false;
      }
      return true;
    });
  }, [items, periodFilter, debouncedSearch]);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      showToast({ type: 'warning', title: 'Title Required', description: 'Enter a routine title.' });
      return;
    }
    setSaving(true);
    try {
      await scheduleService.addScheduleItem({
        title: title.trim(),
        time,
        period,
        subtitle: subtitle.trim(),
      });
      showToast({ type: 'success', title: 'Routine Added', description: title.trim() });
      setAddOpen(false);
      setTitle('');
      setSubtitle('');
      await loadSchedule();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Add Failed',
        description: err instanceof ApiError ? err.message : 'Could not add routine.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleToggle = async (item: ScheduleItem) => {
    setTogglingId(item.id);
    try {
      await scheduleService.toggleScheduleItem({ id: item.id });
      showToast({
        type: 'success',
        title: item.isCompleted ? 'Marked Pending' : 'Routine Completed',
        description: item.title,
      });
      await loadSchedule();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Update Failed',
        description: err instanceof ApiError ? err.message : 'Could not update routine.',
      });
    } finally {
      setTogglingId(null);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await scheduleService.deleteScheduleItem({ id: deleteTarget.id });
      showToast({ type: 'success', title: 'Routine Deleted', description: deleteTarget.title });
      setDeleteTarget(null);
      await loadSchedule();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        description: err instanceof ApiError ? err.message : 'Could not delete routine.',
      });
    } finally {
      setDeleting(false);
    }
  };

  const columns: Column<ScheduleItem>[] = [
    {
      key: 'done',
      header: 'Done',
      className: 'w-14',
      render: (row) => (
        <button
          type="button"
          disabled={togglingId === row.id}
          onClick={() => handleToggle(row)}
          aria-label={`Toggle ${row.title}`}
          className="text-[#38BFFF] hover:text-[#A5EFFF] disabled:opacity-50 cursor-pointer"
        >
          {row.isCompleted ? <CheckCircle2 className="h-5 w-5 text-emerald-400" /> : <Circle className="h-5 w-5" />}
        </button>
      ),
    },
    {
      key: 'title',
      header: 'Routine',
      render: (row) => (
        <div>
          <p className={row.isCompleted ? 'font-semibold line-through text-[#B6C5E0]' : 'font-bold text-[#F1F5FF]'}>
            {row.title}
          </p>
          {row.subtitle && <p className="text-xs text-[#B6C5E0]">{row.subtitle}</p>}
        </div>
      ),
    },
    {
      key: 'period',
      header: 'Period',
      render: (row) => <Badge variant="neutral">{row.period}</Badge>,
    },
    {
      key: 'time',
      header: 'Time',
      render: (row) => <span className="tabular-nums font-medium">{row.time}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => (
        <Badge
          variant={
            row.status === 'Completed'
              ? 'success'
              : row.status === 'Overdue' || row.status === 'Missed'
                ? 'danger'
                : 'mint'
          }
        >
          {row.status}
        </Badge>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      className: 'w-20 text-right',
      render: (row) => (
        <button
          type="button"
          onClick={() => setDeleteTarget(row)}
          aria-label={`Delete ${row.title}`}
          className="rounded-lg p-1.5 text-red-400 hover:bg-red-950/50 cursor-pointer"
        >
          <Trash2 className="h-4 w-4" />
        </button>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Daily Schedule"
        subtitle="Manage your morning, afternoon, and evening routines."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={loadSchedule} leftIcon={<RefreshCw className="h-4 w-4" />}>
              Refresh
            </Button>
            <Button size="sm" onClick={() => setAddOpen(true)} leftIcon={<Plus className="h-4 w-4" />}>
              Add Routine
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
            <Button variant="outline" size="sm" onClick={loadSchedule}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {/* Filters */}
      <Card padding="sm">
        <div className="grid grid-cols-1 md:grid-cols-12 gap-3 items-end">
          <div className="md:col-span-5">
            <Input
              label="Search Routines"
              placeholder="Filter by title or note..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              leftIcon={<Search className="h-4 w-4" />}
            />
          </div>
          <div className="md:col-span-3">
            <Input
              label="Date"
              type="date"
              value={selectedDate}
              onChange={(e) => setSelectedDate(e.target.value)}
              leftIcon={<Calendar className="h-4 w-4" />}
            />
          </div>
          <div className="md:col-span-4">
            <Select label="Period" value={periodFilter} onChange={(e) => setPeriodFilter(e.target.value)}>
              <option value="ALL">All Periods</option>
              <option value="MORNING">Morning</option>
              <option value="AFTERNOON">Afternoon</option>
              <option value="EVENING">Evening</option>
            </Select>
          </div>
        </div>
      </Card>

      <DataTable
        data={filteredItems}
        columns={columns}
        keyExtractor={(row) => row.id}
        loading={loading}
        emptyTitle="No routines match your filter"
        emptyDescription="Try another date or click Add Routine to create one."
      />

      {/* Add Routine Modal */}
      <Dialog
        open={addOpen}
        onClose={() => setAddOpen(false)}
        title="Add Daily Routine"
        description="Schedule a routine item for today."
      >
        <form onSubmit={handleAdd} className="space-y-4">
          <Input
            label="Routine Title"
            placeholder="e.g., Morning Walk"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input label="Time" type="time" value={time} onChange={(e) => setTime(e.target.value)} />
            <Select
              label="Period"
              value={period}
              onChange={(e) => setPeriod(e.target.value as 'MORNING' | 'AFTERNOON' | 'EVENING')}
            >
              <option value="MORNING">Morning</option>
              <option value="AFTERNOON">Afternoon</option>
              <option value="EVENING">Evening</option>
            </Select>
          </div>
          <Textarea
            label="Notes (Optional)"
            placeholder="Gentle instructions or details..."
            value={subtitle}
            onChange={(e) => setSubtitle(e.target.value)}
            rows={2}
          />
          <div className="flex justify-end gap-2.5 pt-2">
            <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              Save Routine
            </Button>
          </div>
        </form>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        title="Delete Routine"
        message={`Remove "${deleteTarget?.title ?? ''}" from your schedule?`}
        confirmLabel="Delete"
        variant="danger"
        loading={deleting}
      />
    </div>
  );
}
