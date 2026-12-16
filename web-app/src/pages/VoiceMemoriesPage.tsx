import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, ArrowLeft, Mic, Plus, RefreshCw, Trash2 } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import {
  Badge,
  Button,
  Card,
  CardSkeleton,
  ConfirmDialog,
  Dialog,
  Input,
} from '../components/ui';
import { useToast } from '../hooks/useToast';
import { ApiError, memoriesService } from '../services';
import { resolveMediaUrl } from '../utilities/media';

interface VoiceRecord {
  id: string;
  title: string;
  author?: string;
  date?: string;
  duration?: string;
  audioUrl?: string | null;
}

export function VoiceMemoriesPage() {
  const { showToast } = useToast();

  const [records, setRecords] = useState<VoiceRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [addOpen, setAddOpen] = useState(false);
  const [title, setTitle] = useState('');
  const [author, setAuthor] = useState('');
  const [duration, setDuration] = useState('0:45');
  const [audioUrl, setAudioUrl] = useState('');
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<VoiceRecord | null>(null);
  const [deleting, setDeleting] = useState(false);

  const loadVoice = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await memoriesService.getVoiceMemories()) as unknown as { records?: VoiceRecord[] };
      setRecords(Array.isArray(res.records) ? res.records : []);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load voice memories.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadVoice();
  }, [loadVoice]);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      showToast({ type: 'warning', title: 'Title Required', description: 'Enter a title for the voice memory.' });
      return;
    }
    setSaving(true);
    try {
      await memoriesService.addVoiceMemory({
        title: title.trim(),
        author: author.trim(),
        duration: duration.trim(),
        audioUrl: audioUrl.trim() || undefined,
      });
      showToast({ type: 'success', title: 'Voice Memory Saved', description: title.trim() });
      setAddOpen(false);
      setTitle('');
      setAuthor('');
      setAudioUrl('');
      await loadVoice();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        description: err instanceof ApiError ? err.message : 'Could not save voice memory.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await memoriesService.deleteVoiceMemory({ id: deleteTarget.id });
      showToast({ type: 'success', title: 'Voice Memory Deleted', description: deleteTarget.title });
      setDeleteTarget(null);
      await loadVoice();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        description: err instanceof ApiError ? err.message : 'Could not delete voice memory.',
      });
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Voice Memories"
        subtitle="Familiar voices, ready to enjoy again."
        actions={
          <>
            <Link to="/memories">
              <Button variant="outline" size="sm" leftIcon={<ArrowLeft className="h-4 w-4" />}>
                Memories
              </Button>
            </Link>
            <Button variant="outline" size="sm" onClick={loadVoice} leftIcon={<RefreshCw className="h-4 w-4" />}>
              Refresh
            </Button>
            <Button size="sm" onClick={() => setAddOpen(true)} leftIcon={<Plus className="h-4 w-4" />}>
              Add Voice Memory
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
            <Button variant="outline" size="sm" onClick={loadVoice}>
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
      ) : records.length === 0 ? (
        <Card className="text-center py-12">
          <Mic className="h-8 w-8 text-[#38BFFF] mx-auto mb-3" />
          <p className="text-base font-bold text-[#F1F5FF]">No voice memories yet</p>
          <p className="text-sm text-[#B6C5E0] mt-1">Save a voice note from family or yourself.</p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          {records.map((rec) => {
            const src = resolveMediaUrl(rec.audioUrl);
            return (
              <Card key={rec.id} className="space-y-3">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <h3 className="font-bold text-base text-[#F1F5FF]">{rec.title}</h3>
                    <p className="text-xs text-[#B6C5E0] mt-0.5">
                      {rec.author || 'Family'} {rec.date ? `• ${rec.date}` : ''}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    {rec.duration && <Badge variant="mint">{rec.duration}</Badge>}
                    <button
                      type="button"
                      onClick={() => setDeleteTarget(rec)}
                      aria-label={`Delete ${rec.title}`}
                      className="rounded-lg p-1.5 text-red-400 hover:bg-red-950/50 cursor-pointer"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
                {src ? (
                  <audio controls src={src} className="w-full" />
                ) : (
                  <p className="text-xs text-[#B6C5E0] italic">No audio file attached.</p>
                )}
              </Card>
            );
          })}
        </div>
      )}

      <Dialog open={addOpen} onClose={() => setAddOpen(false)} title="Add Voice Memory">
        <form onSubmit={handleAdd} className="space-y-4">
          <Input label="Title" placeholder="e.g., Birthday Message from Mom" value={title} onChange={(e) => setTitle(e.target.value)} />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Input label="Speaker / Author" placeholder="e.g., Sarah" value={author} onChange={(e) => setAuthor(e.target.value)} />
            <Input label="Duration" placeholder="e.g., 0:45" value={duration} onChange={(e) => setDuration(e.target.value)} />
          </div>
          <Input
            label="Audio URL / Path (Optional)"
            placeholder="https://... or uploads/voice/..."
            value={audioUrl}
            onChange={(e) => setAudioUrl(e.target.value)}
          />
          <div className="flex justify-end gap-2.5 pt-2">
            <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              Save Voice Memory
            </Button>
          </div>
        </form>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        title="Delete Voice Memory"
        message={`Delete "${deleteTarget?.title ?? ''}"?`}
        confirmLabel="Delete"
        variant="danger"
        loading={deleting}
      />
    </div>
  );
}
