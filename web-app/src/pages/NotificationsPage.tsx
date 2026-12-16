import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, Bell, Check, RefreshCw, Trash2 } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Badge, Button, Card, CardSkeleton } from '../components/ui';
import { useToast } from '../hooks/useToast';
import { ApiError, wellbeingService } from '../services';

interface NotificationItem {
  id: string | number;
  title?: string;
  message?: string;
  body?: string;
  type?: string;
  is_read?: boolean | number;
  isRead?: boolean;
  created_at?: string;
}

export function NotificationsPage() {
  const { showToast } = useToast();
  const [items, setItems] = useState<NotificationItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadNotifications = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await wellbeingService.getNotifications()) as unknown as {
        notifications?: NotificationItem[];
      };
      setItems(Array.isArray(res.notifications) ? res.notifications : []);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load notifications.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadNotifications();
  }, [loadNotifications]);

  const handleMarkRead = async (id: string | number) => {
    try {
      await wellbeingService.markNotificationRead({ id, notification_id: id });
      setItems((prev) =>
        prev.map((n) => (String(n.id) === String(id) ? { ...n, is_read: 1, isRead: true } : n)),
      );
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Update Failed',
        description: err instanceof ApiError ? err.message : 'Could not mark notification read.',
      });
    }
  };

  const handleDelete = async (id: string | number) => {
    try {
      await wellbeingService.deleteNotification({ id, notification_id: id });
      setItems((prev) => prev.filter((n) => String(n.id) !== String(id)));
      showToast({ type: 'success', title: 'Notification Removed' });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        description: err instanceof ApiError ? err.message : 'Could not delete notification.',
      });
    }
  };

  return (
    <div className="space-y-6 max-w-4xl">
      <PageHeader
        title="Notifications"
        subtitle="Care alerts, routine completions, and security notices."
        actions={
          <Button variant="outline" size="sm" onClick={loadNotifications} leftIcon={<RefreshCw className="h-4 w-4" />}>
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
            <Button variant="outline" size="sm" onClick={loadNotifications}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {loading ? (
        <div className="space-y-3">
          <CardSkeleton lines={2} />
          <CardSkeleton lines={2} />
        </div>
      ) : items.length === 0 ? (
        <Card className="text-center py-12">
          <Bell className="h-8 w-8 text-[#38BFFF] mx-auto mb-3" />
          <p className="text-base font-bold text-[#F1F5FF]">You are all caught up</p>
          <p className="text-sm text-[#B6C5E0] mt-1">No notifications to display.</p>
        </Card>
      ) : (
        <div className="space-y-3">
          {items.map((item) => {
            const read = Boolean(item.is_read) || Boolean(item.isRead);
            return (
              <Card
                key={item.id}
                padding="sm"
                variant={read ? 'default' : 'mint'}
                className="flex flex-col sm:flex-row sm:items-center justify-between gap-3"
              >
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-sm text-[#F1F5FF]">{item.title || 'Notification'}</span>
                    {!read && <Badge variant="teal">New</Badge>}
                    {item.type && <Badge variant="neutral">{item.type}</Badge>}
                  </div>
                  <p className="text-sm text-[#F1F5FF]/85">{item.message || item.body}</p>
                  {item.created_at && <p className="text-xs text-[#B6C5E0]">{item.created_at}</p>}
                </div>

                <div className="flex items-center gap-2 shrink-0">
                  {!read && (
                    <Button size="sm" variant="outline" onClick={() => handleMarkRead(item.id)} leftIcon={<Check className="h-3.5 w-3.5" />}>
                      Mark Read
                    </Button>
                  )}
                  <button
                    type="button"
                    onClick={() => handleDelete(item.id)}
                    aria-label="Delete notification"
                    className="rounded-lg p-2 text-red-400 hover:bg-red-950/50 cursor-pointer"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </Card>
            );
          })}
        </div>
      )}
    </div>
  );
}
