import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  Bell,
  Bot,
  Calendar,
  CalendarClock,
  CheckCircle2,
  Circle,
  Gamepad2,
  Images,
  MessageSquareHeart,
  RefreshCw,
  ShieldAlert,
  Sparkles,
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
  StatCard,
} from '../components/ui';
import { useAuth } from '../hooks/useAuth';
import { useToast } from '../hooks/useToast';
import { ApiError, scheduleService, wellbeingService, caregiverService } from '../services';

interface ScheduleItem {
  id: string;
  time: string;
  title: string;
  period: string;
  isCompleted: boolean;
  status: string;
  subtitle?: string | null;
}

interface ReminderItem {
  id: string | number;
  title: string;
  time?: string;
  reminder_time?: string;
  timeOrDate?: string;
  isCompleted?: boolean;
  status?: string;
}

interface MoodOption {
  id: string;
  title: string;
  icon: string;
}

interface ProgressMetric {
  id: string;
  title: string;
  valueText: string;
  subtitle?: string;
  progress: number;
  iconEmoji?: string;
}

interface FamilyUpdateItem {
  id: string | number;
  title?: string;
  message?: string;
  content?: string;
  author?: string;
  created_at?: string;
}

function getGreeting(): string {
  const hour = new Date().getHours();
  if (hour < 12) return 'Good morning';
  if (hour < 17) return 'Good afternoon';
  return 'Good evening';
}

export function PatientDashboardPage() {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [schedule, setSchedule] = useState<ScheduleItem[]>([]);
  const [reminders, setReminders] = useState<ReminderItem[]>([]);
  const [moods, setMoods] = useState<MoodOption[]>([]);
  const [selectedMoodId, setSelectedMoodId] = useState('');
  const [checkInNote, setCheckInNote] = useState('');
  const [hasCheckInToday, setHasCheckInToday] = useState(false);
  const [savingCheckIn, setSavingCheckIn] = useState(false);
  const [progressMetrics, setProgressMetrics] = useState<ProgressMetric[]>([]);
  const [familyUpdates, setFamilyUpdates] = useState<FamilyUpdateItem[]>([]);
  const [unreadNotifications, setUnreadNotifications] = useState(0);
  const [togglingId, setTogglingId] = useState<string | null>(null);

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [schedRes, remRes, checkinRes, progRes, famRes, notifRes] = await Promise.all([
        scheduleService.getSchedule(),
        scheduleService.getReminders(),
        wellbeingService.getDailyCheckIn(),
        wellbeingService.getProgress(),
        caregiverService.getFamilyUpdates(),
        wellbeingService.getNotifications(),
      ]);

      const sData = schedRes as unknown as { items?: ScheduleItem[] };
      setSchedule(Array.isArray(sData.items) ? sData.items : []);

      const rData = remRes as unknown as { reminders?: ReminderItem[]; data?: ReminderItem[] };
      const remList = Array.isArray(rData.reminders) ? rData.reminders : Array.isArray(rData.data) ? rData.data : [];
      setReminders(remList);

      const cData = checkinRes as unknown as {
        hasCheckInToday?: boolean;
        moods?: MoodOption[];
        selectedMoodId?: string;
        noteText?: string;
      };
      setHasCheckInToday(Boolean(cData.hasCheckInToday));
      setMoods(Array.isArray(cData.moods) ? cData.moods : []);
      setSelectedMoodId(cData.selectedMoodId ?? '');
      setCheckInNote(cData.noteText ?? '');

      const pData = progRes as unknown as { metrics?: ProgressMetric[]; items?: ProgressMetric[] };
      setProgressMetrics(Array.isArray(pData.metrics) ? pData.metrics : Array.isArray(pData.items) ? pData.items : []);

      const fData = famRes as unknown as { updates?: FamilyUpdateItem[]; data?: FamilyUpdateItem[] };
      const updatesList = Array.isArray(fData.updates) ? fData.updates : Array.isArray(fData.data) ? fData.data : [];
      setFamilyUpdates(updatesList.slice(0, 4));

      const nData = notifRes as unknown as {
        unreadCount?: number;
        notifications?: Array<{ is_read?: boolean | number; isRead?: boolean }>;
      };
      if (typeof nData.unreadCount === 'number') {
        setUnreadNotifications(nData.unreadCount);
      } else if (Array.isArray(nData.notifications)) {
        setUnreadNotifications(nData.notifications.filter((n) => !n.is_read && !n.isRead).length);
      } else {
        setUnreadNotifications(0);
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load dashboard data.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  const handleToggleSchedule = async (item: ScheduleItem) => {
    setTogglingId(item.id);
    try {
      await scheduleService.toggleScheduleItem({ id: item.id });
      const nextCompleted = !item.isCompleted;
      setSchedule((prev) =>
        prev.map((row) =>
          row.id === item.id
            ? { ...row, isCompleted: nextCompleted, status: nextCompleted ? 'Completed' : 'Pending' }
            : row,
        ),
      );
      showToast({
        type: 'success',
        title: item.isCompleted ? 'Marked Pending' : 'Routine Completed',
        description: item.title,
      });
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

  const handleSaveCheckIn = async () => {
    if (!selectedMoodId) {
      showToast({ type: 'warning', title: 'Select a mood', description: 'Please choose how you feel today.' });
      return;
    }
    const chosen = moods.find((m) => m.id === selectedMoodId);
    setSavingCheckIn(true);
    try {
      await wellbeingService.saveDailyCheckIn({
        mood_id: selectedMoodId,
        mood_name: chosen?.title ?? '',
        mood_icon: chosen?.icon ?? '',
        note: checkInNote.trim(),
      });
      setHasCheckInToday(true);
      showToast({ type: 'success', title: 'Check-In Saved', description: 'Your daily mood check-in is recorded.' });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        description: err instanceof ApiError ? err.message : 'Could not save check-in.',
      });
    } finally {
      setSavingCheckIn(false);
    }
  };

  const completedRoutines = schedule.filter((s) => s.isCompleted).length;
  const completedReminders = reminders.filter(
    (r) => r.isCompleted || String(r.status || '').toLowerCase() === 'completed',
  ).length;
  const selectedMood = moods.find((m) => m.id === selectedMoodId);
  const formattedDate = new Date().toLocaleDateString(undefined, {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
  });

  const scheduleColumns: Column<ScheduleItem>[] = [
    {
      key: 'done',
      header: 'Done',
      className: 'w-14',
      render: (row) => (
        <button
          type="button"
          disabled={togglingId === row.id}
          onClick={() => handleToggleSchedule(row)}
          aria-label={`Toggle ${row.title}`}
          className="text-[#38BFFF] hover:text-[#A5EFFF] disabled:opacity-50 cursor-pointer"
        >
          {row.isCompleted ? <CheckCircle2 className="h-5 w-5 text-emerald-400" /> : <Circle className="h-5 w-5" />}
        </button>
      ),
    },
    {
      key: 'title',
      header: 'Activity',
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
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title={`${getGreeting()}, ${user?.name?.split(' ')[0] ?? 'Friend'}`}
        subtitle={`${formattedDate} — Let's take today one moment at a time.`}
        actions={
          <>
            <Button variant="outline" size="sm" onClick={loadDashboard} leftIcon={<RefreshCw className="h-4 w-4" />}>
              Refresh
            </Button>
            <Link to="/companion">
              <Button size="sm" leftIcon={<Bot className="h-4 w-4" />}>
                AI Companion
              </Button>
            </Link>
          </>
        }
      />

      {/* Android-matching Daily Check-In Banner + 2x2 Feature Grid */}
      <div className="space-y-4">
        <Link
          to="/daily-check-in"
          className="flex items-center justify-between gap-4 rounded-2xl border border-[#274A8A] bg-[#0D1730] px-5 py-4 hover:border-[#38BFFF] transition"
        >
          <div className="flex items-center gap-3.5">
            <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#102B61] border border-[#38BFFF]/30 text-xl">
              🌤️
            </span>
            <div>
              <p className="text-base font-bold text-[#F1F5FF]">Daily Check-in</p>
              <p className="text-xs text-[#B6C5E0]">How are you feeling today?</p>
            </div>
          </div>
          <span className="text-sm font-bold text-[#38BFFF] shrink-0">
            {hasCheckInToday ? 'Updated →' : 'Check in →'}
          </span>
        </Link>

        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
          <Link
            to="/companion"
            className="rounded-2xl border border-[#1E3A6E] bg-[#111F3D] p-5 hover:border-[#38BFFF] hover:-translate-y-0.5 transition"
          >
            <div className="text-2xl mb-2">💬</div>
            <p className="font-bold text-[#F1F5FF] text-sm sm:text-base">AI Companion</p>
            <p className="text-xs text-[#B6C5E0] mt-0.5">Chat &amp; gentle support</p>
          </Link>

          <Link
            to="/memories"
            className="rounded-2xl border border-[#1E3A6E] bg-[#0D1730] p-5 hover:border-[#38BFFF] hover:-translate-y-0.5 transition"
          >
            <div className="text-2xl mb-2">🖼️</div>
            <p className="font-bold text-[#F1F5FF] text-sm sm:text-base">Memory Journey</p>
            <p className="text-xs text-[#B6C5E0] mt-0.5">Stories, album &amp; voice</p>
          </Link>

          <Link
            to="/games"
            className="rounded-2xl border border-[#1E3A6E] bg-[#142244] p-5 hover:border-[#38BFFF] hover:-translate-y-0.5 transition"
          >
            <div className="text-2xl mb-2">🧩</div>
            <p className="font-bold text-[#F1F5FF] text-sm sm:text-base">Brain Games</p>
            <p className="text-xs text-[#B6C5E0] mt-0.5">Memory &amp; focus play</p>
          </Link>

          <Link
            to="/schedule"
            className="rounded-2xl border border-[#1E3A6E] bg-[#111F3D] p-5 hover:border-[#38BFFF] hover:-translate-y-0.5 transition"
          >
            <div className="text-2xl mb-2">📅</div>
            <p className="font-bold text-[#F1F5FF] text-sm sm:text-base">Daily Schedule</p>
            <p className="text-xs text-[#B6C5E0] mt-0.5">Today&apos;s routine steps</p>
          </Link>
        </div>
      </div>

      {error && (
        <Card className="border-red-800/60 bg-red-950/50">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-start gap-2.5 text-red-200">
              <AlertCircle className="h-5 w-5 shrink-0 mt-0.5 text-red-400" />
              <div>
                <p className="font-bold text-sm">Could not load dashboard</p>
                <p className="text-xs mt-0.5">{error}</p>
              </div>
            </div>
            <Button variant="outline" size="sm" onClick={loadDashboard}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {/* Summary Stat Cards */}
      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <CardSkeleton lines={1} />
          <CardSkeleton lines={1} />
          <CardSkeleton lines={1} />
          <CardSkeleton lines={1} />
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <StatCard
            label="Today's Routines"
            value={`${completedRoutines} / ${schedule.length}`}
            hint={schedule.length === 0 ? 'No routines scheduled' : `${schedule.length - completedRoutines} remaining`}
            icon={<Calendar className="h-5 w-5" />}
          />
          <StatCard
            label="Reminders"
            value={`${completedReminders} / ${reminders.length}`}
            hint={reminders.length === 0 ? 'No reminders yet' : `${reminders.length - completedReminders} active`}
            icon={<CalendarClock className="h-5 w-5" />}
            variant="mint"
          />
          <StatCard
            label="Daily Mood"
            value={hasCheckInToday && selectedMood ? `${selectedMood.icon} ${selectedMood.title}` : 'Not Set'}
            hint={hasCheckInToday ? 'Checked in today' : 'Tap below to check in'}
            icon={<Sparkles className="h-5 w-5" />}
          />
          <StatCard
            label="Notifications"
            value={unreadNotifications}
            hint={unreadNotifications === 0 ? 'All caught up' : 'Unread alerts'}
            icon={<Bell className="h-5 w-5" />}
          />
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Today's Schedule */}
        <div className="lg:col-span-8 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-bold text-[#F1F5FF]">Today&apos;s Schedule</h2>
            <Link to="/schedule" className="text-xs font-bold text-[#38BFFF] hover:underline">
              View Full Schedule
            </Link>
          </div>
          <DataTable
            data={schedule}
            columns={scheduleColumns}
            keyExtractor={(row) => row.id}
            loading={loading}
            emptyTitle="No routines scheduled for today"
            emptyDescription="Add a gentle daily routine in the Schedule page to get started."
          />
        </div>

        {/* Daily Check-In Widget */}
        <div className="lg:col-span-4 space-y-6">
          <Card variant="default">
            <CardHeader>
              <div>
                <CardTitle>Daily Check-In</CardTitle>
                <CardDescription>How are you feeling today?</CardDescription>
              </div>
              {hasCheckInToday && <Badge variant="success">Saved</Badge>}
            </CardHeader>
            <CardContent className="space-y-4">
              {loading ? (
                <CardSkeleton lines={2} />
              ) : moods.length === 0 ? (
                <p className="text-xs text-[#B6C5E0]">Mood options unavailable.</p>
              ) : (
                <>
                  <div className="grid grid-cols-3 gap-2">
                    {moods.map((mood) => {
                      const active = selectedMoodId === mood.id;
                      return (
                        <button
                          key={mood.id}
                          type="button"
                          onClick={() => setSelectedMoodId(mood.id)}
                          className={`flex flex-col items-center justify-center rounded-xl border p-2.5 text-xs font-semibold transition cursor-pointer ${
                            active
                              ? 'border-[#38BFFF] bg-[#102B61] text-[#A5EFFF]'
                              : 'border-[#1E3A6E] bg-[#0D1730] text-[#F1F5FF] hover:bg-[#050817]'
                          }`}
                        >
                          <span className="text-xl mb-1">{mood.icon}</span>
                          <span className="truncate max-w-full">{mood.title}</span>
                        </button>
                      );
                    })}
                  </div>
                  <Input
                    label="Optional Note"
                    placeholder="Add a brief note..."
                    value={checkInNote}
                    onChange={(e) => setCheckInNote(e.target.value)}
                  />
                  <Button fullWidth loading={savingCheckIn} onClick={handleSaveCheckIn}>
                    {hasCheckInToday ? 'Update Check-In' : 'Save Check-In'}
                  </Button>
                </>
              )}
            </CardContent>
          </Card>

          {/* Quick Shortcuts */}
          <Card variant="mint" padding="md">
            <h3 className="text-sm font-bold text-[#F1F5FF] mb-3">Quick Shortcuts</h3>
            <div className="grid grid-cols-2 gap-2.5">
              <Link
                to="/memories"
                className="flex items-center gap-2 rounded-xl bg-[#0D1730] p-3 text-xs font-bold text-[#F1F5FF] hover:bg-[#050817] transition"
              >
                <Images className="h-4 w-4 text-[#38BFFF]" />
                <span>Memories</span>
              </Link>
              <Link
                to="/games"
                className="flex items-center gap-2 rounded-xl bg-[#0D1730] p-3 text-xs font-bold text-[#F1F5FF] hover:bg-[#050817] transition"
              >
                <Gamepad2 className="h-4 w-4 text-[#38BFFF]" />
                <span>Brain Games</span>
              </Link>
              <Link
                to="/reminders"
                className="flex items-center gap-2 rounded-xl bg-[#0D1730] p-3 text-xs font-bold text-[#F1F5FF] hover:bg-[#050817] transition"
              >
                <CalendarClock className="h-4 w-4 text-[#38BFFF]" />
                <span>Reminders</span>
              </Link>
              <Link
                to="/support"
                className="flex items-center gap-2 rounded-xl bg-red-950/50 border border-red-800/60 p-3 text-xs font-bold text-red-300 hover:bg-red-900/60 transition"
              >
                <ShieldAlert className="h-4 w-4" />
                <span>Support &amp; SOS</span>
              </Link>
            </div>
          </Card>
        </div>
      </div>

      {/* Progress & Family Updates */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card>
          <CardHeader>
            <div>
              <CardTitle>Activity Progress</CardTitle>
              <CardDescription>Live metrics from your MindBridge records.</CardDescription>
            </div>
            <Link to="/progress" className="text-xs font-bold text-[#38BFFF] hover:underline">
              Details
            </Link>
          </CardHeader>
          <CardContent className="space-y-4">
            {loading ? (
              <CardSkeleton lines={3} />
            ) : progressMetrics.length === 0 ? (
              <p className="text-sm text-[#B6C5E0]">No activity progress recorded yet.</p>
            ) : (
              progressMetrics.slice(0, 4).map((metric) => {
                const pct = Math.max(0, Math.min(100, Math.round((metric.progress || 0) * 100)));
                return (
                  <div key={metric.id} className="space-y-1.5">
                    <div className="flex items-center justify-between text-xs font-semibold">
                      <span className="text-[#F1F5FF]">
                        {metric.iconEmoji ? `${metric.iconEmoji} ` : ''}
                        {metric.title}
                      </span>
                      <span className="text-[#B6C5E0] tabular-nums">{metric.valueText}</span>
                    </div>
                    <div className="h-2.5 w-full rounded-full bg-[#050817] overflow-hidden">
                      <div
                        className="h-full rounded-full bg-[#147BFF] transition-all duration-300"
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                  </div>
                );
              })
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <div>
              <CardTitle>Family Updates</CardTitle>
              <CardDescription>Recent notes and shared moments from family.</CardDescription>
            </div>
            <Link to="/family/updates" className="text-xs font-bold text-[#38BFFF] hover:underline">
              All Updates
            </Link>
          </CardHeader>
          <CardContent>
            {loading ? (
              <CardSkeleton lines={3} />
            ) : familyUpdates.length === 0 ? (
              <div className="rounded-xl bg-[#050817] p-5 text-center">
                <MessageSquareHeart className="h-6 w-6 text-[#38BFFF] mx-auto mb-2" />
                <p className="text-sm font-semibold text-[#F1F5FF]">No family updates yet</p>
                <p className="text-xs text-[#B6C5E0] mt-1">Updates from connected family members will appear here.</p>
              </div>
            ) : (
              <div className="space-y-3">
                {familyUpdates.map((upd) => (
                  <div key={upd.id} className="rounded-xl border border-[#162B54] bg-[#111F3D] p-3.5">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold text-[#38BFFF]">{upd.author || upd.title || 'Family'}</span>
                      {upd.created_at && <span className="text-[11px] text-[#B6C5E0]">{upd.created_at}</span>}
                    </div>
                    <p className="mt-1 text-sm text-[#F1F5FF]">{upd.message || upd.content || upd.title}</p>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
