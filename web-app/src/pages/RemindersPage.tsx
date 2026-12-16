import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  Circle,
  Pencil,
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

interface ReminderRecord {
  id: string;
  title: string;
  description?: string;
  timeOrDate?: string;
  rawDate?: string;
  rawTime?: string;
  repeatType?: string;
  isCompleted?: boolean;
  detailedStatus?: string;
  category?: string;
}

export function RemindersPage() {
  const { showToast } = useToast();

  const [reminders, setReminders] = useState<ReminderRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [categoryFilter, setCategoryFilter] = useState('ALL');
  const [search, setSearch] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ReminderRecord | null>(null);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [date, setDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [time, setTime] = useState('10:00');
  const [repeatType, setRepeatType] = useState('None');
  const [saving, setSaving] = useState(false);

  const [togglingId, setTogglingId] = useState<string | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<ReminderRecord | null>(null);
  const [deleting, setDeleting] = useState(false);

  const loadReminders = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await scheduleService.getReminders()) as unknown as {
        reminders?: ReminderRecord[];
        data?: ReminderRecord[];
      };
      const list = Array.isArray(res.reminders) ? res.reminders : Array.isArray(res.data) ? res.data : [];
      setReminders(list);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load reminders.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadReminders();
  }, [loadReminders]);

  const debouncedSearch = useDebouncedValue(search, 220);

  const filtered = useMemo(() => {
    const q = debouncedSearch.trim().toLowerCase();
    return reminders.filter((r) => {
      if (categoryFilter !== 'ALL' && (r.category || 'today') !== categoryFilter) return false;
      if (q && !r.title.toLowerCase().includes(q) && !(r.description || '').toLowerCase().includes(q)) {
        return false;
      }
      return true;
    });
  }, [reminders, categoryFilter, debouncedSearch]);

  const openCreate = () => {
    setEditing(null);
    setTitle('');
    setDescription('');
    setDate(new Date().toISOString().slice(0, 10));
    setTime('10:00');
    setRepeatType('None');
    setModalOpen(true);
  };

  const openEdit = (row: ReminderRecord) => {
    setEditing(row);
    setTitle(row.title);
    setDescription(row.description || '');
    setDate(row.rawDate || new Date().toISOString().slice(0, 10));
    setTime((row.rawTime || '10:00:00').slice(0, 5));
    setRepeatType(row.repeatType || 'None');
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      showToast({ type: 'warning', title: 'Title Required', description: 'Please enter a reminder title.' });
      return;
    }
    setSaving(true);
    try {
      if (editing) {
        await scheduleService.editReminder({
          id: editing.id,
          title: title.trim(),
          description: description.trim(),
          date,
          time,
          repeat_type: repeatType,
        });
        showToast({ type: 'success', title: 'Reminder Updated', description: title.trim() });
      } else {
        await scheduleService.addReminder({
          title: title.trim(),
          description: description.trim(),
          date,
          time,
          repeat_type: repeatType,
        });
        showToast({ type: 'success', title: 'Reminder Created', description: title.trim() });
      }
      setModalOpen(false);
      await loadReminders();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        description: err instanceof ApiError ? err.message : 'Could not save reminder.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleToggle = async (row: ReminderRecord) => {
    setTogglingId(row.id);
    try {
      await scheduleService.toggleReminder({ id: row.id });
      showToast({
        type: 'success',
        title: row.isCompleted ? 'Marked Pending' : 'Reminder Completed',
        description: row.title,
      });
      await loadReminders();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Update Failed',
        description: err instanceof ApiError ? err.message : 'Could not toggle reminder.',
      });
    } finally {
      setTogglingId(null);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await scheduleService.deleteReminder({ id: deleteTarget.id });
      showToast({ type: 'success', title: 'Reminder Deleted', description: deleteTarget.title });
      setDeleteTarget(null);
      await loadReminders();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        description: err instanceof ApiError ? err.message : 'Could not delete reminder.',
      });
    } finally {
      setDeleting(false);
    }
  };

  const columns: Column<ReminderRecord>[] = [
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
      header: 'Reminder',
      render: (row) => (
        <div>
          <p className={row.isCompleted ? 'font-semibold line-through text-[#B6C5E0]' : 'font-bold text-[#F1F5FF]'}>
            {row.title}
          </p>
          {row.description && <p className="text-xs text-[#B6C5E0]">{row.description}</p>}
        </div>
      ),
    },
    {
      key: 'when',
      header: 'Schedule',
      render: (row) => <span className="text-xs font-medium text-[#F1F5FF]">{row.timeOrDate || 'Scheduled'}</span>,
    },
    {
      key: 'repeat',
      header: 'Repeat',
      render: (row) => <Badge variant="neutral">{row.repeatType || 'None'}</Badge>,
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => {
        const st = row.detailedStatus || (row.isCompleted ? 'Completed' : 'To do');
        return (
          <Badge variant={st === 'Completed' ? 'success' : st === 'Overdue' || st === 'Missed' ? 'danger' : 'mint'}>
            {st}
          </Badge>
        );
      },
    },
    {
      key: 'actions',
      header: 'Actions',
      className: 'w-24 text-right',
      render: (row) => (
        <div className="inline-flex items-center gap-1">
          <button
            type="button"
            onClick={() => openEdit(row)}
            aria-label={`Edit ${row.title}`}
            className="rounded-lg p-1.5 text-[#38BFFF] hover:bg-[#050817] cursor-pointer"
          >
            <Pencil className="h-4 w-4" />
          </button>
          <button
            type="button"
            onClick={() => setDeleteTarget(row)}
            aria-label={`Delete ${row.title}`}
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
        title="Reminders"
        subtitle="One-time and recurring reminders for medications, hydration, and tasks."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={loadReminders} leftIcon={<RefreshCw className="h-4 w-4" />}>
              Refresh
            </Button>
            <Button size="sm" onClick={openCreate} leftIcon={<Plus className="h-4 w-4" />}>
              Add Reminder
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
            <Button variant="outline" size="sm" onClick={loadReminders}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      <Card padding="sm">
        <div className="grid grid-cols-1 md:grid-cols-12 gap-3">
          <div className="md:col-span-8">
            <Input
              label="Search Reminders"
              placeholder="Search by title or description..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              leftIcon={<Search className="h-4 w-4" />}
            />
          </div>
          <div className="md:col-span-4">
            <Select label="Category" value={categoryFilter} onChange={(e) => setCategoryFilter(e.target.value)}>
              <option value="ALL">All Reminders</option>
              <option value="today">Today</option>
              <option value="upcoming">Upcoming</option>
              <option value="history">History</option>
            </Select>
          </div>
        </div>
      </Card>

      <DataTable
        data={filtered}
        columns={columns}
        keyExtractor={(row) => row.id}
        loading={loading}
        emptyTitle="No reminders found"
        emptyDescription="Click Add Reminder to create a new reminder."
      />

      <Dialog
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editing ? 'Edit Reminder' : 'Add Reminder'}
        description="Set date, time, and repeat schedule."
      >
        <form onSubmit={handleSave} className="space-y-4">
          <Input
            label="Title"
            placeholder="e.g., Drink a glass of water"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Input label="Date" type="date" value={date} onChange={(e) => setDate(e.target.value)} />
            <Input label="Time" type="time" value={time} onChange={(e) => setTime(e.target.value)} />
            <Select label="Repeat" value={repeatType} onChange={(e) => setRepeatType(e.target.value)}>
              <option value="None">One-time</option>
              <option value="Daily">Daily</option>
              <option value="Weekly">Weekly</option>
              <option value="Monthly">Monthly</option>
            </Select>
          </div>
          <Textarea
            label="Description (Optional)"
            placeholder="Helpful details..."
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            rows={2}
          />
          <div className="flex justify-end gap-2.5 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              {editing ? 'Update Reminder' : 'Save Reminder'}
            </Button>
          </div>
        </form>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        title="Delete Reminder"
        message={`Delete "${deleteTarget?.title ?? ''}"?`}
        confirmLabel="Delete"
        variant="danger"
        loading={deleting}
      />
    </div>
  );
}
