import React, { useCallback, useEffect, useState } from 'react';
import { AlertCircle, MapPin, Plus, RefreshCw, Trash2 } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import {
  Button,
  Card,
  CardContent,
  CardHeader,
  CardTitle,
  CardSkeleton,
  ConfirmDialog,
  Dialog,
  Input,
  Textarea,
} from '../components/ui';
import { useToast } from '../hooks/useToast';
import { ApiError, wellbeingService } from '../services';

interface PlaceItem {
  id: string;
  title: string;
  description?: string;
  address?: string;
  iconEmoji?: string;
}

export function SafePlacesPage() {
  const { showToast } = useToast();

  const [places, setPlaces] = useState<PlaceItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [addOpen, setAddOpen] = useState(false);
  const [title, setTitle] = useState('');
  const [address, setAddress] = useState('');
  const [description, setDescription] = useState('');
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<PlaceItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const loadPlaces = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await wellbeingService.getPlaces()) as unknown as { places?: PlaceItem[] };
      setPlaces(Array.isArray(res.places) ? res.places : []);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load safe places.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadPlaces();
  }, [loadPlaces]);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      showToast({ type: 'warning', title: 'Title Required', description: 'Enter a place name.' });
      return;
    }
    setSaving(true);
    try {
      await wellbeingService.addPlace({
        title: title.trim(),
        address: address.trim(),
        description: description.trim(),
      });
      showToast({ type: 'success', title: 'Place Saved', description: title.trim() });
      setAddOpen(false);
      setTitle('');
      setAddress('');
      setDescription('');
      await loadPlaces();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        description: err instanceof ApiError ? err.message : 'Could not save place.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await wellbeingService.deletePlace({ id: deleteTarget.id });
      showToast({ type: 'success', title: 'Place Removed', description: deleteTarget.title });
      setDeleteTarget(null);
      await loadPlaces();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        description: err instanceof ApiError ? err.message : 'Could not delete place.',
      });
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Safe Places"
        subtitle="Places you know, with helpful directions and notes."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={loadPlaces} leftIcon={<RefreshCw className="h-4 w-4" />}>
              Refresh
            </Button>
            <Button size="sm" onClick={() => setAddOpen(true)} leftIcon={<Plus className="h-4 w-4" />}>
              Add Safe Place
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
            <Button variant="outline" size="sm" onClick={loadPlaces}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          <CardSkeleton lines={2} />
          <CardSkeleton lines={2} />
        </div>
      ) : places.length === 0 ? (
        <Card className="text-center py-12">
          <MapPin className="h-8 w-8 text-[#38BFFF] mx-auto mb-3" />
          <p className="text-base font-bold text-[#F1F5FF]">No safe places saved yet</p>
          <p className="text-sm text-[#B6C5E0] mt-1">Add familiar places like Home, Park, or Clinic.</p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {places.map((place) => (
            <Card key={place.id}>
              <CardHeader className="mb-2">
                <div className="flex items-center gap-2.5">
                  <span className="text-2xl">{place.iconEmoji || '🏡'}</span>
                  <CardTitle className="text-base">{place.title}</CardTitle>
                </div>
                <button
                  type="button"
                  onClick={() => setDeleteTarget(place)}
                  aria-label={`Delete ${place.title}`}
                  className="rounded-lg p-1.5 text-red-400 hover:bg-red-950/50 cursor-pointer"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </CardHeader>
              <CardContent className="space-y-2">
                {place.address && (
                  <p className="text-xs font-semibold text-[#38BFFF] flex items-center gap-1.5">
                    <MapPin className="h-3.5 w-3.5 shrink-0" />
                    <span>{place.address}</span>
                  </p>
                )}
                {place.description && <p className="text-sm text-[#B6C5E0]">{place.description}</p>}
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <Dialog open={addOpen} onClose={() => setAddOpen(false)} title="Add Safe Place">
        <form onSubmit={handleAdd} className="space-y-4">
          <Input label="Place Name" placeholder="e.g., Home, Riverside Park" value={title} onChange={(e) => setTitle(e.target.value)} />
          <Input label="Address" placeholder="Street, landmark, or neighborhood" value={address} onChange={(e) => setAddress(e.target.value)} />
          <Textarea label="Notes" placeholder="How to get there or why it feels comfortable..." value={description} onChange={(e) => setDescription(e.target.value)} rows={2} />
          <div className="flex justify-end gap-2.5 pt-2">
            <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              Save Place
            </Button>
          </div>
        </form>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        title="Delete Safe Place"
        message={`Remove "${deleteTarget?.title ?? ''}"?`}
        confirmLabel="Remove"
        variant="danger"
        loading={deleting}
      />
    </div>
  );
}
