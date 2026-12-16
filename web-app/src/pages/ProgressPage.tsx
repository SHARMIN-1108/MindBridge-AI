import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, RefreshCw, TrendingUp } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Card, CardContent, CardDescription, CardHeader, CardTitle, CardSkeleton, Button } from '../components/ui';
import { ApiError, wellbeingService } from '../services';

interface ProgressMetric {
  id: string;
  title: string;
  valueText: string;
  subtitle?: string;
  progress: number;
  iconEmoji?: string;
}

export function ProgressPage() {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [metrics, setMetrics] = useState<ProgressMetric[]>([]);
  const [banner, setBanner] = useState('');
  const [footer, setFooter] = useState('');

  const loadProgress = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await wellbeingService.getProgress()) as unknown as {
        metrics?: ProgressMetric[];
        bannerMessage?: string;
        footerText?: string;
      };
      setMetrics(Array.isArray(res.metrics) ? res.metrics : []);
      setBanner(res.bannerMessage || '');
      setFooter(res.footerText || '');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load progress.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadProgress();
  }, [loadProgress]);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Activity Progress"
        subtitle={banner || 'Real-time overview of routines, reminders, memories, and brain games.'}
        actions={
          <Button variant="outline" size="sm" onClick={loadProgress} leftIcon={<RefreshCw className="h-4 w-4" />}>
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
            <Button variant="outline" size="sm" onClick={loadProgress}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <CardSkeleton lines={2} />
          <CardSkeleton lines={2} />
        </div>
      ) : metrics.length === 0 ? (
        <Card className="text-center py-12">
          <TrendingUp className="h-8 w-8 text-[#38BFFF] mx-auto mb-3" />
          <p className="text-base font-bold text-[#F1F5FF]">No progress metrics yet</p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          {metrics.map((m) => {
            const pct = Math.max(0, Math.min(100, Math.round((m.progress || 0) * 100)));
            return (
              <Card key={m.id}>
                <CardHeader className="mb-3">
                  <div>
                    <CardTitle className="text-base">
                      {m.iconEmoji ? `${m.iconEmoji} ` : ''}
                      {m.title}
                    </CardTitle>
                    {m.subtitle && <CardDescription>{m.subtitle}</CardDescription>}
                  </div>
                  <span className="text-sm font-extrabold text-[#38BFFF] tabular-nums">{m.valueText}</span>
                </CardHeader>
                <CardContent>
                  <div className="h-3 w-full rounded-full bg-[#050817] overflow-hidden">
                    <div
                      className="h-full rounded-full bg-[#147BFF] transition-all duration-300"
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                </CardContent>
              </Card>
            );
          })}
        </div>
      )}

      {footer && (
        <Card variant="soft" padding="sm">
          <p className="text-xs text-[#B6C5E0]">{footer}</p>
        </Card>
      )}
    </div>
  );
}
