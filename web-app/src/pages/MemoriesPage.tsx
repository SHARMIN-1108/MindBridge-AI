import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, BookHeart, Image, Mic, Plus, RefreshCw, Search, Trash2 } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import {
  Badge,
  Button,
  Card,
  CardSkeleton,
  ConfirmDialog,
  Dialog,
  Input,
  Textarea,
} from '../components/ui';
import { useDebouncedValue } from '../hooks/useDebouncedValue';
import { useToast } from '../hooks/useToast';
import { ApiError, memoriesService } from '../services';
import { resolveMediaUrl } from '../utilities/media';

interface MemoryItem {
  id: string;
  date?: string;
  title: string;
  description?: string;
  duration?: string;
  imageUrl?: string | null;
  audioUrl?: string | null;
}

export function MemoriesPage({ openAddInitially = false }: { openAddInitially?: boolean }) {
  const { showToast } = useToast();

  const [memories, setMemories] = useState<MemoryItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState('');

  const [addOpen, setAddOpen] = useState(openAddInitially);
  const [title, setTitle] = useState('');
  const [date, setDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [people, setPeople] = useState('');
  const [description, setDescription] = useState('');
  const [imageUrl, setImageUrl] = useState('');
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<MemoryItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const loadMemories = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await memoriesService.getMemories()) as unknown as { memories?: MemoryItem[] };
      setMemories(Array.isArray(res.memories) ? res.memories : []);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load memories.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadMemories();
  }, [loadMemories]);

  const debouncedSearch = useDebouncedValue(search, 220);

  const filtered = useMemo(() => {
    const q = debouncedSearch.trim().toLowerCase();
    if (!q) return memories;
    return memories.filter(
      (m) =>
        m.title.toLowerCase().includes(q) ||
        (m.description || '').toLowerCase().includes(q) ||
        (m.date || '').toLowerCase().includes(q),
    );
  }, [memories, debouncedSearch]);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      showToast({ type: 'warning', title: 'Title Required', description: 'Please enter a memory title.' });
      return;
    }
    setSaving(true);
    try {
      await memoriesService.addMemory({
        title: title.trim(),
        date,
        associatedPeople: people.trim(),
        description: description.trim(),
        imageUrl: imageUrl.trim(),
      });
      showToast({ type: 'success', title: 'Memory Saved', description: title.trim() });
      setAddOpen(false);
      setTitle('');
      setPeople('');
      setDescription('');
      setImageUrl('');
      await loadMemories();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        description: err instanceof ApiError ? err.message : 'Could not save memory.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await memoriesService.deleteMemory({ id: deleteTarget.id });
      showToast({ type: 'success', title: 'Memory Removed', description: deleteTarget.title });
      setDeleteTarget(null);
      await loadMemories();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        description: err instanceof ApiError ? err.message : 'Could not delete memory.',
      });
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="My Memory Journey"
        subtitle="The people and moments that make you, you."
        actions={
          <>
            <Link to="/memories/album">
              <Button variant="outline" size="sm" leftIcon={<Image className="h-4 w-4" />}>
                Photo Album
              </Button>
            </Link>
            <Link to="/memories/voice">
              <Button variant="outline" size="sm" leftIcon={<Mic className="h-4 w-4" />}>
                Voice Memories
              </Button>
            </Link>
            <Button variant="outline" size="sm" onClick={loadMemories} leftIcon={<RefreshCw className="h-4 w-4" />}>
              Refresh
            </Button>
            <Button size="sm" onClick={() => setAddOpen(true)} leftIcon={<Plus className="h-4 w-4" />}>
              Add Memory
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
            <Button variant="outline" size="sm" onClick={loadMemories}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      <Card padding="sm">
        <Input
          placeholder="Search memories by title, date, or story..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          leftIcon={<Search className="h-4 w-4" />}
        />
      </Card>

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          <CardSkeleton lines={3} />
          <CardSkeleton lines={3} />
          <CardSkeleton lines={3} />
        </div>
      ) : filtered.length === 0 ? (
        <Card className="text-center py-12">
          <BookHeart className="h-8 w-8 text-[#38BFFF] mx-auto mb-3" />
          <p className="text-base font-bold text-[#F1F5FF]">No memories found</p>
          <p className="text-sm text-[#B6C5E0] mt-1">Click Add Memory to preserve a cherished moment.</p>
        </Card>
      ) : (
        <div className="space-y-6">
          {filtered.map((mem) => {
            const imgSrc = resolveMediaUrl(mem.imageUrl);
            return (
              <div key={mem.id} className="space-y-2.5">
                {/* Timeline Date Header with blue dot & Delete link (matching MemoryScreen.kt) */}
                <div className="flex items-center justify-between gap-3 px-1">
                  <div className="flex items-center gap-2.5">
                    <span className="h-2.5 w-2.5 rounded-full bg-[#147BFF] ring-4 ring-[#147BFF]/20" />
                    <span className="text-xs font-bold text-[#A5EFFF]">{mem.date || 'Saved Memory'}</span>
                  </div>
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(mem)}
                    aria-label={`Delete ${mem.title}`}
                    className="inline-flex items-center gap-1 text-xs font-semibold text-[#38BFFF] hover:text-red-400 cursor-pointer"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                    <span>Delete</span>
                  </button>
                </div>

                <Link to={`/memories/${mem.id}`} className="block">
                  <Card interactive className="flex flex-col sm:flex-row items-start sm:items-center gap-4">
                    <div className="h-24 w-full sm:w-28 shrink-0 rounded-xl bg-[#102B61] border border-[#1E3A6E] flex items-center justify-center overflow-hidden">
                      {imgSrc ? (
                        <img
                          src={imgSrc}
                          alt={mem.title}
                          loading="lazy"
                          decoding="async"
                          className="h-full w-full object-cover"
                        />
                      ) : (
                        <BookHeart className="h-7 w-7 text-[#A5EFFF]" />
                      )}
                    </div>

                    <div className="flex-1 min-w-0 space-y-1">
                      <div className="flex items-center justify-between gap-2">
                        <h3 className="text-base font-bold text-[#F1F5FF] truncate">{mem.title}</h3>
                        <Badge variant="mint">{mem.duration || 'Story'}</Badge>
                      </div>
                      <p className="text-sm text-[#B6C5E0] line-clamp-2">
                        {mem.description || 'Tap to view full memory details.'}
                      </p>
                    </div>
                  </Card>
                </Link>
              </div>
            );
          })}

          <Button fullWidth size="lg" onClick={() => setAddOpen(true)} leftIcon={<Plus className="h-4 w-4" />}>
            + Add a Memory
          </Button>
        </div>
      )}

      <Dialog open={addOpen} onClose={() => setAddOpen(false)} title="Add Memory" description="Save a special memory.">
        <form onSubmit={handleAdd} className="space-y-4">
          <Input label="Title" placeholder="e.g., Sunday Family Lunch" value={title} onChange={(e) => setTitle(e.target.value)} />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Input label="Date" type="date" value={date} onChange={(e) => setDate(e.target.value)} />
            <Input label="People Involved" placeholder="e.g., Sarah, David" value={people} onChange={(e) => setPeople(e.target.value)} />
          </div>
          <Input
            label="Photo URL / Path (Optional)"
            placeholder="https://... or uploads/photos/..."
            value={imageUrl}
            onChange={(e) => setImageUrl(e.target.value)}
          />
          <Textarea
            label="Memory Story"
            placeholder="Describe this moment..."
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            rows={3}
          />
          <div className="flex justify-end gap-2.5 pt-2">
            <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              Save Memory
            </Button>
          </div>
        </form>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        title="Delete Memory"
        message={`Delete "${deleteTarget?.title ?? ''}"?`}
        confirmLabel="Delete"
        variant="danger"
        loading={deleting}
      />
    </div>
  );
}
