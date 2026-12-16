import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, ArrowLeft, ImagePlus, RefreshCw, Trash2 } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import {
  Badge,
  Button,
  Card,
  CardSkeleton,
  ConfirmDialog,
  Dialog,
  Input,
  Select,
} from '../components/ui';
import { useToast } from '../hooks/useToast';
import { ApiError, memoriesService } from '../services';
import { resolveMediaUrl } from '../utilities/media';

interface AlbumPhoto {
  id: string;
  title: string;
  date?: string;
  emojiThumb?: string;
  imageUrl?: string;
  personName?: string;
}

export function AlbumPage() {
  const { showToast } = useToast();

  const [category, setCategory] = useState('');
  const [photos, setPhotos] = useState<AlbumPhoto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [addOpen, setAddOpen] = useState(false);
  const [title, setTitle] = useState('');
  const [personName, setPersonName] = useState('');
  const [photoCat, setPhotoCat] = useState('MY_FAMILY');
  const [imagePath, setImagePath] = useState('');
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<AlbumPhoto | null>(null);
  const [deleting, setDeleting] = useState(false);

  const loadPhotos = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await memoriesService.getPhotos(category ? { category } : undefined)) as unknown as {
        photos?: AlbumPhoto[];
      };
      setPhotos(Array.isArray(res.photos) ? res.photos : []);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load photo album.');
    } finally {
      setLoading(false);
    }
  }, [category]);

  useEffect(() => {
    loadPhotos();
  }, [loadPhotos]);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      showToast({ type: 'warning', title: 'Title Required', description: 'Enter a photo caption or title.' });
      return;
    }
    setSaving(true);
    try {
      await memoriesService.addPhoto({
        title: title.trim(),
        personName: personName.trim(),
        category: photoCat,
        imagePath: imagePath.trim() || undefined,
      });
      showToast({ type: 'success', title: 'Photo Added', description: title.trim() });
      setAddOpen(false);
      setTitle('');
      setPersonName('');
      setImagePath('');
      await loadPhotos();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Add Failed',
        description: err instanceof ApiError ? err.message : 'Could not add photo.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await memoriesService.deletePhoto({ id: deleteTarget.id });
      showToast({ type: 'success', title: 'Photo Removed', description: deleteTarget.title });
      setDeleteTarget(null);
      await loadPhotos();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        description: err instanceof ApiError ? err.message : 'Could not delete photo.',
      });
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Family Photo Album"
        subtitle="Familiar faces, special days, and places you love."
        actions={
          <>
            <Link to="/memories">
              <Button variant="outline" size="sm" leftIcon={<ArrowLeft className="h-4 w-4" />}>
                Memories
              </Button>
            </Link>
            <Button variant="outline" size="sm" onClick={loadPhotos} leftIcon={<RefreshCw className="h-4 w-4" />}>
              Refresh
            </Button>
            <Button size="sm" onClick={() => setAddOpen(true)} leftIcon={<ImagePlus className="h-4 w-4" />}>
              Add Photo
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
            <Button variant="outline" size="sm" onClick={loadPhotos}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      <div className="flex flex-wrap gap-2">
        {[
          { value: '', label: 'All Photos' },
          { value: 'MY_FAMILY', label: 'My Family' },
          { value: 'SPECIAL_DAYS', label: 'Special Days' },
          { value: 'PLACES_I_LOVE', label: 'Places I Love' },
        ].map((tab) => (
          <Button
            key={tab.value || 'all'}
            variant={category === tab.value ? 'primary' : 'outline'}
            size="sm"
            onClick={() => setCategory(tab.value)}
          >
            {tab.label}
          </Button>
        ))}
      </div>

      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          <CardSkeleton lines={3} />
          <CardSkeleton lines={3} />
          <CardSkeleton lines={3} />
        </div>
      ) : photos.length === 0 ? (
        <Card className="text-center py-12">
          <p className="text-base font-bold text-[#F1F5FF]">No photos in this album yet</p>
          <p className="text-sm text-[#B6C5E0] mt-1">Click Add Photo to save a family photo.</p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
          {photos.map((photo) => {
            const imgSrc = resolveMediaUrl(photo.imageUrl);
            return (
              <Card key={photo.id} padding="sm" className="overflow-hidden">
                <div className="h-48 w-full rounded-xl bg-[#050817] flex items-center justify-center overflow-hidden mb-3">
                  {imgSrc ? (
                    <img src={imgSrc} alt={photo.title} loading="lazy" decoding="async" className="h-full w-full object-cover" />
                  ) : (
                    <span className="text-4xl">{photo.emojiThumb || '👥'}</span>
                  )}
                </div>
                <div className="flex items-start justify-between gap-2 px-1">
                  <div>
                    <p className="font-bold text-sm text-[#F1F5FF]">{photo.title}</p>
                    <div className="flex items-center gap-2 mt-1">
                      {photo.personName && <Badge variant="mint">{photo.personName}</Badge>}
                      {photo.date && <span className="text-xs text-[#B6C5E0]">{photo.date}</span>}
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(photo)}
                    aria-label={`Delete ${photo.title}`}
                    className="rounded-lg p-1.5 text-red-400 hover:bg-red-950/50 cursor-pointer"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </Card>
            );
          })}
        </div>
      )}

      <Dialog open={addOpen} onClose={() => setAddOpen(false)} title="Add Album Photo">
        <form onSubmit={handleAdd} className="space-y-4">
          <Input label="Photo Title" placeholder="e.g., Family Picnic" value={title} onChange={(e) => setTitle(e.target.value)} />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Input label="Person Name" placeholder="e.g., Emma" value={personName} onChange={(e) => setPersonName(e.target.value)} />
            <Select label="Category" value={photoCat} onChange={(e) => setPhotoCat(e.target.value)}>
              <option value="MY_FAMILY">My Family</option>
              <option value="SPECIAL_DAYS">Special Days</option>
              <option value="PLACES_I_LOVE">Places I Love</option>
            </Select>
          </div>
          <Input
            label="Image URL / Path"
            placeholder="https://... or uploads/photos/..."
            value={imagePath}
            onChange={(e) => setImagePath(e.target.value)}
          />
          <div className="flex justify-end gap-2.5 pt-2">
            <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              Save Photo
            </Button>
          </div>
        </form>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        title="Delete Photo"
        message={`Remove "${deleteTarget?.title ?? ''}" from the album?`}
        confirmLabel="Delete"
        variant="danger"
        loading={deleting}
      />
    </div>
  );
}
