import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { BookOpen, Building2, Edit2, MapPin, Plus, Users } from 'lucide-react';
import { Modal } from '../components/Modal';
import { EmptyState, ErrorBanner, LoadingSpinner } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage } from '../utils/formatters';
import { EducationCentre } from '../utils/types';

export const CentresPage: React.FC = () => {
  const { hasRole } = useAuth();
  const isAdmin = hasRole('ADMIN');
  const queryClient = useQueryClient();

  const [selectedCentreId, setSelectedCentreId] = useState<string>('');
  const [centreModalOpen, setCentreModalOpen] = useState(false);
  const [editingCentre, setEditingCentre] = useState<EducationCentre | null>(null);
  const [classModalOpen, setClassModalOpen] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [centreForm, setCentreForm] = useState({
    code: '',
    name: '',
    district: '',
    villageOrTown: '',
    address: '',
    coordinatorName: '',
    contactPhone: '',
    capacity: 50,
  });

  const [classForm, setClassForm] = useState({
    code: '',
    name: '',
    gradeLevel: '',
    centreId: '',
    schedule: 'Mon-Sat 4:30 PM - 6:30 PM',
    academicYear: '2026-2027',
    subjectsText: 'Mathematics, English, Science',
  });

  const centresQuery = useQuery({
    queryKey: ['centres'],
    queryFn: () => emsApi.listCentres(0, 50),
  });

  const classesQuery = useQuery({
    queryKey: ['classes', selectedCentreId || 'all'],
    queryFn: () => emsApi.listClasses(selectedCentreId || undefined),
  });

  const saveCentreMutation = useMutation({
    mutationFn: () =>
      editingCentre
        ? emsApi.updateCentre(editingCentre.id, centreForm)
        : emsApi.createCentre(centreForm),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['centres'] });
      setCentreModalOpen(false);
      setEditingCentre(null);
      setFormError(null);
    },
    onError: (err) => setFormError(extractErrorMessage(err)),
  });

  const saveClassMutation = useMutation({
    mutationFn: () =>
      emsApi.createClass({
        code: classForm.code,
        name: classForm.name,
        gradeLevel: classForm.gradeLevel,
        centreId: classForm.centreId,
        schedule: classForm.schedule,
        academicYear: classForm.academicYear,
        subjects: classForm.subjectsText
          .split(',')
          .map((s) => s.trim())
          .filter(Boolean),
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['classes'] });
      queryClient.invalidateQueries({ queryKey: ['centres'] });
      setClassModalOpen(false);
      setFormError(null);
    },
    onError: (err) => setFormError(extractErrorMessage(err)),
  });

  const openCreateCentre = () => {
    setEditingCentre(null);
    setFormError(null);
    setCentreForm({
      code: '',
      name: '',
      district: '',
      villageOrTown: '',
      address: '',
      coordinatorName: '',
      contactPhone: '',
      capacity: 50,
    });
    setCentreModalOpen(true);
  };

  const openEditCentre = (c: EducationCentre) => {
    setEditingCentre(c);
    setFormError(null);
    setCentreForm({
      code: c.code,
      name: c.name,
      district: c.district,
      villageOrTown: c.villageOrTown,
      address: c.address || '',
      coordinatorName: c.coordinatorName || '',
      contactPhone: c.contactPhone || '',
      capacity: c.capacity,
    });
    setCentreModalOpen(true);
  };

  const centres = centresQuery.data?.content || [];
  const classes = classesQuery.data || [];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Education Centres & Classes</h1>
          <p className="text-sm text-slate-500">
            Manage rural Tamil Nadu learning centres and evening grade batches.
          </p>
        </div>
        {isAdmin && (
          <div className="flex flex-wrap gap-2.5">
            <button
              type="button"
              onClick={() => {
                setFormError(null);
                setClassForm((prev) => ({ ...prev, centreId: centres[0]?.id || '' }));
                setClassModalOpen(true);
              }}
              className="btn-secondary"
            >
              <Plus className="h-4 w-4" />
              Add Class
            </button>
            <button type="button" onClick={openCreateCentre} className="btn-teal">
              <Plus className="h-4 w-4" />
              Add Centre
            </button>
          </div>
        )}
      </div>

      {centresQuery.isError && (
        <ErrorBanner message={extractErrorMessage(centresQuery.error)} onRetry={() => centresQuery.refetch()} />
      )}

      {centresQuery.isLoading ? (
        <LoadingSpinner label="Loading education centres..." />
      ) : centres.length === 0 ? (
        <EmptyState title="No centres available" description="No education centres are assigned or registered yet." />
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {centres.map((c) => (
            <div
              key={c.id}
              className={`card p-5 transition-colors ${
                selectedCentreId === c.id ? 'ring-2 ring-teal-600' : ''
              }`}
            >
              <div className="flex items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-xs font-semibold text-teal-700">{c.code}</span>
                    <StatusBadge value={c.active ? 'ACTIVE' : 'INACTIVE'} />
                  </div>
                  <h2 className="mt-1 text-base font-bold text-navy-900">{c.name}</h2>
                  <p className="mt-0.5 text-xs text-slate-500 flex items-center gap-1">
                    <MapPin className="h-3.5 w-3.5" />
                    {c.villageOrTown}, {c.district} District, {c.state}
                  </p>
                </div>
                {isAdmin && (
                  <button
                    type="button"
                    onClick={() => openEditCentre(c)}
                    className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"
                    aria-label={`Edit ${c.name}`}
                  >
                    <Edit2 className="h-4 w-4" />
                  </button>
                )}
              </div>

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3 text-xs text-slate-600">
                <div className="flex items-center gap-4">
                  <span className="flex items-center gap-1">
                    <Users className="h-3.5 w-3.5 text-navy-700" />
                    <strong>{c.studentCount}</strong> / {c.capacity} students
                  </span>
                  <span className="flex items-center gap-1">
                    <BookOpen className="h-3.5 w-3.5 text-teal-700" />
                    <strong>{c.classCount}</strong> classes
                  </span>
                </div>
                <button
                  type="button"
                  onClick={() => setSelectedCentreId(selectedCentreId === c.id ? '' : c.id)}
                  className="font-medium text-teal-700 hover:underline"
                >
                  {selectedCentreId === c.id ? 'Show all classes' : 'Filter classes'}
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Classes Section */}
      <div className="card p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Building2 className="h-4 w-4 text-teal-600" />
            <h2 className="text-sm font-semibold text-navy-900">
              Learning Batches {selectedCentreId ? '(Filtered)' : '(All Permitted Centres)'}
            </h2>
          </div>
          {selectedCentreId && (
            <button
              type="button"
              onClick={() => setSelectedCentreId('')}
              className="text-xs font-medium text-teal-700 hover:underline"
            >
              Clear filter
            </button>
          )}
        </div>

        {classes.length === 0 ? (
          <EmptyState title="No classes found" description="Create a learning batch for this centre." />
        ) : (
          <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-3">
            {classes.map((cls) => (
              <div key={cls.id} className="rounded-xl border border-slate-200/80 p-4">
                <div className="flex items-center justify-between">
                  <span className="font-mono text-xs font-semibold text-navy-700">{cls.code}</span>
                  <span className="text-xs font-medium text-teal-700">{cls.gradeLevel}</span>
                </div>
                <p className="mt-1 text-sm font-semibold text-navy-900">{cls.name}</p>
                <p className="text-xs text-slate-500">{cls.centreName}</p>
                {cls.schedule && <p className="mt-2 text-xs text-slate-600">{cls.schedule}</p>}
                {cls.subjects.length > 0 && (
                  <p className="mt-1.5 text-[11px] text-slate-500">Subjects: {cls.subjects.join(', ')}</p>
                )}
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Centre Modal */}
      <Modal
        open={centreModalOpen}
        onClose={() => setCentreModalOpen(false)}
        title={editingCentre ? 'Edit Education Centre' : 'Add Education Centre'}
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            saveCentreMutation.mutate();
          }}
          className="space-y-4"
        >
          {formError && <ErrorBanner message={formError} />}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="label-text">Centre Code *</label>
              <input
                type="text"
                required
                value={centreForm.code}
                onChange={(e) => setCentreForm({ ...centreForm, code: e.target.value })}
                className="input-field"
                placeholder="VGE-TN-05"
              />
            </div>
            <div>
              <label className="label-text">Capacity *</label>
              <input
                type="number"
                min={1}
                required
                value={centreForm.capacity}
                onChange={(e) => setCentreForm({ ...centreForm, capacity: Number(e.target.value) })}
                className="input-field"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="label-text">Centre Name *</label>
              <input
                type="text"
                required
                value={centreForm.name}
                onChange={(e) => setCentreForm({ ...centreForm, name: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">District *</label>
              <input
                type="text"
                required
                value={centreForm.district}
                onChange={(e) => setCentreForm({ ...centreForm, district: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Village / Town *</label>
              <input
                type="text"
                required
                value={centreForm.villageOrTown}
                onChange={(e) => setCentreForm({ ...centreForm, villageOrTown: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Coordinator Name</label>
              <input
                type="text"
                value={centreForm.coordinatorName}
                onChange={(e) => setCentreForm({ ...centreForm, coordinatorName: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Contact Phone</label>
              <input
                type="text"
                value={centreForm.contactPhone}
                onChange={(e) => setCentreForm({ ...centreForm, contactPhone: e.target.value })}
                className="input-field"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCentreModalOpen(false)} className="btn-secondary">Cancel</button>
            <button type="submit" disabled={saveCentreMutation.isPending} className="btn-primary">
              {saveCentreMutation.isPending ? 'Saving...' : 'Save Centre'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Class Modal */}
      <Modal
        open={classModalOpen}
        onClose={() => setClassModalOpen(false)}
        title="Add Learning Class"
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            saveClassMutation.mutate();
          }}
          className="space-y-4"
        >
          {formError && <ErrorBanner message={formError} />}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="label-text">Class Code *</label>
              <input
                type="text"
                required
                value={classForm.code}
                onChange={(e) => setClassForm({ ...classForm, code: e.target.value })}
                className="input-field"
                placeholder="CLS-TN01-C"
              />
            </div>
            <div>
              <label className="label-text">Grade Level *</label>
              <input
                type="text"
                required
                value={classForm.gradeLevel}
                onChange={(e) => setClassForm({ ...classForm, gradeLevel: e.target.value })}
                className="input-field"
                placeholder="Grade 6-8"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="label-text">Class Name *</label>
              <input
                type="text"
                required
                value={classForm.name}
                onChange={(e) => setClassForm({ ...classForm, name: e.target.value })}
                className="input-field"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="label-text">Education Centre *</label>
              <select
                required
                value={classForm.centreId}
                onChange={(e) => setClassForm({ ...classForm, centreId: e.target.value })}
                className="input-field"
              >
                <option value="">Select centre</option>
                {centres.map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
            </div>
            <div className="sm:col-span-2">
              <label className="label-text">Schedule</label>
              <input
                type="text"
                value={classForm.schedule}
                onChange={(e) => setClassForm({ ...classForm, schedule: e.target.value })}
                className="input-field"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="label-text">Subjects (comma-separated)</label>
              <input
                type="text"
                value={classForm.subjectsText}
                onChange={(e) => setClassForm({ ...classForm, subjectsText: e.target.value })}
                className="input-field"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setClassModalOpen(false)} className="btn-secondary">Cancel</button>
            <button type="submit" disabled={saveClassMutation.isPending} className="btn-primary">
              {saveClassMutation.isPending ? 'Saving...' : 'Create Class'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
