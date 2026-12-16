import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertCircle, Mail, Pencil, Phone, Plus, RefreshCw, Search, Trash2, Users } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import {
  Badge,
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
import { useDebouncedValue } from '../hooks/useDebouncedValue';
import { useToast } from '../hooks/useToast';
import { ApiError, wellbeingService } from '../services';

interface PersonItem {
  id: string;
  name: string;
  relationship: string;
  notes?: string;
  phoneNumber?: string;
  email?: string;
}

export function ImportantPeoplePage() {
  const { showToast } = useToast();

  const [people, setPeople] = useState<PersonItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<PersonItem | null>(null);
  const [name, setName] = useState('');
  const [relationship, setRelationship] = useState('Family');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [email, setEmail] = useState('');
  const [notes, setNotes] = useState('');
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<PersonItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const loadPeople = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = (await wellbeingService.getImportantPeople()) as unknown as { people?: PersonItem[] };
      setPeople(Array.isArray(res.people) ? res.people : []);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load important people.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadPeople();
  }, [loadPeople]);

  const debouncedSearch = useDebouncedValue(search, 220);

  const filtered = useMemo(() => {
    const q = debouncedSearch.trim().toLowerCase();
    if (!q) return people;
    return people.filter(
      (p) => p.name.toLowerCase().includes(q) || p.relationship.toLowerCase().includes(q),
    );
  }, [people, debouncedSearch]);

  const openAdd = () => {
    setEditing(null);
    setName('');
    setRelationship('Family');
    setPhoneNumber('');
    setEmail('');
    setNotes('');
    setModalOpen(true);
  };

  const openEdit = (p: PersonItem) => {
    setEditing(p);
    setName(p.name);
    setRelationship(p.relationship);
    setPhoneNumber(p.phoneNumber || '');
    setEmail(p.email || '');
    setNotes(p.notes || '');
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      showToast({ type: 'warning', title: 'Name Required', description: 'Enter the person’s name.' });
      return;
    }
    setSaving(true);
    try {
      const payload = {
        ...(editing ? { id: editing.id } : {}),
        name: name.trim(),
        relationship: relationship.trim() || 'Family',
        phoneNumber: phoneNumber.trim(),
        phone_number: phoneNumber.trim(),
        email: email.trim(),
        notes: notes.trim(),
      };
      if (editing) {
        await wellbeingService.editImportantPerson(payload);
        showToast({ type: 'success', title: 'Person Updated', description: name.trim() });
      } else {
        await wellbeingService.addImportantPerson(payload);
        showToast({ type: 'success', title: 'Person Added', description: name.trim() });
      }
      setModalOpen(false);
      await loadPeople();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Save Failed',
        description: err instanceof ApiError ? err.message : 'Could not save person.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await wellbeingService.deleteImportantPerson({ id: deleteTarget.id });
      showToast({ type: 'success', title: 'Removed', description: deleteTarget.name });
      setDeleteTarget(null);
      await loadPeople();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        description: err instanceof ApiError ? err.message : 'Could not remove person.',
      });
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Important People"
        subtitle="Keep track of family members, friends, and trusted contacts."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={loadPeople} leftIcon={<RefreshCw className="h-4 w-4" />}>
              Refresh
            </Button>
            <Button size="sm" onClick={openAdd} leftIcon={<Plus className="h-4 w-4" />}>
              Add Person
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
            <Button variant="outline" size="sm" onClick={loadPeople}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      <Card padding="sm">
        <Input
          placeholder="Search people by name or relationship..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          leftIcon={<Search className="h-4 w-4" />}
        />
      </Card>

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          <CardSkeleton lines={3} />
          <CardSkeleton lines={3} />
        </div>
      ) : filtered.length === 0 ? (
        <Card className="text-center py-12">
          <Users className="h-8 w-8 text-[#38BFFF] mx-auto mb-3" />
          <p className="text-base font-bold text-[#F1F5FF]">No people added yet</p>
          <p className="text-sm text-[#B6C5E0] mt-1">Add family members and friends to keep their details handy.</p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {filtered.map((person) => (
            <Card key={person.id}>
              <CardHeader className="mb-2">
                <div>
                  <CardTitle className="text-base">{person.name}</CardTitle>
                  <Badge variant="mint" className="mt-1">
                    {person.relationship}
                  </Badge>
                </div>
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    onClick={() => openEdit(person)}
                    aria-label={`Edit ${person.name}`}
                    className="rounded-lg p-1.5 text-[#38BFFF] hover:bg-[#050817] cursor-pointer"
                  >
                    <Pencil className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(person)}
                    aria-label={`Delete ${person.name}`}
                    className="rounded-lg p-1.5 text-red-400 hover:bg-red-950/50 cursor-pointer"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </CardHeader>
              <CardContent className="space-y-2">
                {person.phoneNumber && (
                  <a href={`tel:${person.phoneNumber}`} className="flex items-center gap-2 text-xs font-semibold text-[#38BFFF] hover:underline">
                    <Phone className="h-3.5 w-3.5" />
                    <span>{person.phoneNumber}</span>
                  </a>
                )}
                {person.email && (
                  <p className="flex items-center gap-2 text-xs text-[#B6C5E0]">
                    <Mail className="h-3.5 w-3.5" />
                    <span>{person.email}</span>
                  </p>
                )}
                {person.notes && <p className="text-sm text-[#F1F5FF] pt-1">{person.notes}</p>}
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <Dialog open={modalOpen} onClose={() => setModalOpen(false)} title={editing ? 'Edit Person' : 'Add Important Person'}>
        <form onSubmit={handleSave} className="space-y-4">
          <Input label="Name" placeholder="e.g., Sarah" value={name} onChange={(e) => setName(e.target.value)} />
          <Input label="Relationship" placeholder="e.g., Daughter, Friend, Doctor" value={relationship} onChange={(e) => setRelationship(e.target.value)} />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Input label="Phone Number" placeholder="+1 555 0100" value={phoneNumber} onChange={(e) => setPhoneNumber(e.target.value)} />
            <Input label="Email" type="email" placeholder="sarah@example.com" value={email} onChange={(e) => setEmail(e.target.value)} />
          </div>
          <Textarea label="Notes" placeholder="Helpful context or favorite memories..." value={notes} onChange={(e) => setNotes(e.target.value)} rows={2} />
          <div className="flex justify-end gap-2.5 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              Save
            </Button>
          </div>
        </form>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        title="Remove Person"
        message={`Remove "${deleteTarget?.name ?? ''}"?`}
        confirmLabel="Remove"
        variant="danger"
        loading={deleting}
      />
    </div>
  );
}
