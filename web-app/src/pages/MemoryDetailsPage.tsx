import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { AlertCircle, ArrowLeft, Calendar, Users } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Badge, Button, Card, CardContent, CardSkeleton } from '../components/ui';
import { ApiError, memoriesService } from '../services';
import { resolveMediaUrl } from '../utilities/media';

interface MemoryDetail {
  id: string;
  title: string;
  date?: string;
  subtitle?: string;
  description?: string;
  associatedPeople?: string;
  imageUrl?: string | null;
  audioUrl?: string | null;
}

export function MemoryDetailsPage() {
  const { id } = useParams();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [memory, setMemory] = useState<MemoryDetail | null>(null);

  const loadDetail = useCallback(async () => {
    if (!id) return;
    setLoading(true);
    setError(null);
    try {
      const res = (await memoriesService.getMemoryDetails(id)) as unknown as {
        memory?: MemoryDetail;
        data?: MemoryDetail;
      };
      setMemory(res.memory ?? res.data ?? null);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load memory details.');
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    loadDetail();
  }, [loadDetail]);

  const imgSrc = resolveMediaUrl(memory?.imageUrl);
  const audioSrc = resolveMediaUrl(memory?.audioUrl);

  return (
    <div className="space-y-6 max-w-3xl">
      <PageHeader
        title={memory?.title || 'Memory Details'}
        subtitle={memory?.subtitle || 'Preserved moment'}
        actions={
          <Link to="/memories">
            <Button variant="outline" size="sm" leftIcon={<ArrowLeft className="h-4 w-4" />}>
              Back to Memories
            </Button>
          </Link>
        }
      />

      {error && (
        <Card className="border-red-800/60 bg-red-950/50">
          <div className="flex items-center justify-between gap-3 text-red-200 text-sm">
            <div className="flex items-center gap-2">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
            <Button variant="outline" size="sm" onClick={loadDetail}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {loading ? (
        <CardSkeleton lines={5} />
      ) : !memory ? (
        <Card className="text-center py-10">
          <p className="text-sm text-[#B6C5E0]">Memory not found.</p>
        </Card>
      ) : (
        <Card className="space-y-5">
          {imgSrc && (
            <img
              src={imgSrc}
              alt={memory.title}
              className="w-full max-h-96 object-cover rounded-xl border border-[#1E3A6E]"
            />
          )}
          <div className="flex flex-wrap gap-2">
            {memory.date && (
              <Badge variant="mint">
                <Calendar className="h-3.5 w-3.5" />
                {memory.date}
              </Badge>
            )}
            {memory.associatedPeople && (
              <Badge variant="neutral">
                <Users className="h-3.5 w-3.5" />
                {memory.associatedPeople}
              </Badge>
            )}
          </div>
          <CardContent className="text-base leading-relaxed whitespace-pre-line">
            {memory.description || 'No additional story details.'}
          </CardContent>
          {audioSrc && (
            <div className="pt-2">
              <audio controls src={audioSrc} className="w-full" />
            </div>
          )}
        </Card>
      )}
    </div>
  );
}
