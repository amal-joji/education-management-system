import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Edit2, Plus, Search } from 'lucide-react';
import { Column, DataTable } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { EmptyState, ErrorBanner, LoadingSpinner } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage, formatDate } from '../utils/formatters';
import { Volunteer, VolunteerStatus } from '../utils/types';

export const VolunteersPage: React.FC = () => {
  const queryClient = useQueryClient();
  const [q, setQ] = useState('');
  const [page, setPage] = useState(0);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Volunteer | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    phone: '',
    qualification: '',
    subjectsText: 'Mathematics, English',
    assignedCentreIds: [] as string[],
    status: 'ACTIVE' as VolunteerStatus,
  });

  const centresQuery = useQuery({
    queryKey: ['centres'],
    queryFn: () => emsApi.listCentres(0, 100),
  });

  const volunteersQuery = useQuery({
    queryKey: ['volunteers', q, page],
    queryFn: () => emsApi.listVolunteers({ q: q || undefined, page, size: 15 }),
  });

  const createMutation = useMutation({
    mutationFn: () =>
      emsApi.createVolunteer({
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        password: form.password,
        phone: form.phone.trim() || undefined,
        qualification: form.qualification.trim() || undefined,
        assignedCentreIds: form.assignedCentreIds,
        subjects: form.subjectsText
          .split(',')
          .map((s) => s.trim())
          .filter(Boolean),
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['volunteers'] });
      queryClient.invalidateQueries({ queryKey: ['analytics-dashboard'] });
      setModalOpen(false);
      setFormError(null);
    },
    onError: (err) => setFormError(extractErrorMessage(err)),
  });

  const updateMutation = useMutation({
    mutationFn: () =>
      emsApi.updateVolunteer(editing!.id, {
        fullName: form.fullName.trim(),
        phone: form.phone.trim() || undefined,
        qualification: form.qualification.trim() || undefined,
        assignedCentreIds: form.assignedCentreIds,
        subjects: form.subjectsText
          .split(',')
          .map((s) => s.trim())
          .filter(Boolean),
        status: form.status,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['volunteers'] });
      setModalOpen(false);
      setEditing(null);
      setFormError(null);
    },
    onError: (err) => setFormError(extractErrorMessage(err)),
  });

  const openCreate = () => {
    setEditing(null);
    setFormError(null);
    setForm({
      fullName: '',
      email: '',
      password: '',
      phone: '',
      qualification: '',
      subjectsText: 'Mathematics, English',
      assignedCentreIds: [],
      status: 'ACTIVE',
    });
    setModalOpen(true);
  };

  const openEdit = (v: Volunteer) => {
    setEditing(v);
    setFormError(null);
    setForm({
      fullName: v.fullName,
      email: v.email,
      password: '',
      phone: v.phone || '',
      qualification: v.qualification || '',
      subjectsText: v.subjects.join(', '),
      assignedCentreIds: v.assignedCentreIds,
      status: v.status,
    });
    setModalOpen(true);
  };

  const toggleCentre = (id: string) => {
    setForm((prev) => ({
      ...prev,
      assignedCentreIds: prev.assignedCentreIds.includes(id)
        ? prev.assignedCentreIds.filter((c) => c !== id)
        : [...prev.assignedCentreIds, id],
    }));
  };

  const columns: Column<Volunteer>[] = [
    {
      key: 'code',
      header: 'ID',
      render: (v) => <span className="font-mono text-xs font-semibold text-navy-800">{v.volunteerCode}</span>,
    },
    {
      key: 'name',
      header: 'Volunteer',
      render: (v) => (
        <div>
          <p className="font-semibold text-navy-900">{v.fullName}</p>
          <p className="text-xs text-slate-500">{v.email}</p>
        </div>
      ),
    },
    {
      key: 'centres',
      header: 'Assigned Centres',
      render: (v) => (
        <span className="text-xs text-slate-700">
          {v.assignedCentreNames.length > 0 ? v.assignedCentreNames.join(', ') : 'Unassigned'}
        </span>
      ),
    },
    {
      key: 'subjects',
      header: 'Subjects',
      render: (v) => <span className="text-xs text-slate-600">{v.subjects.join(', ') || '—'}</span>,
    },
    {
      key: 'joined',
      header: 'Joined',
      render: (v) => <span className="text-xs text-slate-500">{formatDate(v.joinedDate)}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: (v) => <StatusBadge value={v.status} />,
    },
    {
      key: 'action',
      header: '',
      className: 'text-right',
      render: (v) => (
        <button
          type="button"
          onClick={() => openEdit(v)}
          className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-navy-800 hover:bg-slate-50"
        >
          <Edit2 className="h-3.5 w-3.5" />
          Assign / Edit
        </button>
      ),
    },
  ];

  const volunteers = volunteersQuery.data?.content || [];
  const centres = centresQuery.data?.content || [];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Volunteer Management</h1>
          <p className="text-sm text-slate-500">
            Register teaching volunteers and assign them to education centres.
          </p>
        </div>
        <button type="button" onClick={openCreate} className="btn-teal">
          <Plus className="h-4 w-4" />
          Register Volunteer
        </button>
      </div>

      <div className="card p-4">
        <div className="relative max-w-sm">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input
            type="search"
            value={q}
            onChange={(e) => {
              setQ(e.target.value);
              setPage(0);
            }}
            placeholder="Search volunteers by name or email..."
            className="input-field pl-9"
          />
        </div>
      </div>

      {volunteersQuery.isError && (
        <ErrorBanner message={extractErrorMessage(volunteersQuery.error)} onRetry={() => volunteersQuery.refetch()} />
      )}

      {volunteersQuery.isLoading ? (
        <LoadingSpinner label="Loading volunteers..." />
      ) : volunteers.length === 0 ? (
        <EmptyState title="No volunteers found" description="Register a volunteer to get started." />
      ) : (
        <DataTable
          data={volunteers}
          columns={columns}
          keyExtractor={(v) => v.id}
          page={volunteersQuery.data?.page ?? 0}
          totalPages={volunteersQuery.data?.totalPages ?? 1}
          onPageChange={setPage}
          mobileRender={(v) => (
            <div className="space-y-1.5">
              <div className="flex items-center justify-between">
                <span className="font-mono text-xs text-teal-700 font-semibold">{v.volunteerCode}</span>
                <StatusBadge value={v.status} />
              </div>
              <p className="font-semibold text-navy-900">{v.fullName}</p>
              <p className="text-xs text-slate-500">{v.assignedCentreNames.join(', ') || 'Unassigned'}</p>
              <button type="button" onClick={() => openEdit(v)} className="btn-secondary mt-2 px-3 py-1 text-xs">
                Manage Assignment
              </button>
            </div>
          )}
        />
      )}

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editing ? `Edit Volunteer — ${editing.volunteerCode}` : 'Register New Volunteer'}
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (editing) updateMutation.mutate();
            else createMutation.mutate();
          }}
          className="space-y-4"
        >
          {formError && <ErrorBanner message={formError} />}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="label-text">Full Name *</label>
              <input
                type="text"
                required
                value={form.fullName}
                onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                className="input-field"
              />
            </div>
            {!editing && (
              <>
                <div>
                  <label className="label-text">Email *</label>
                  <input
                    type="email"
                    required
                    value={form.email}
                    onChange={(e) => setForm({ ...form, email: e.target.value })}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="label-text">Initial Password *</label>
                  <input
                    type="password"
                    required
                    minLength={8}
                    value={form.password}
                    onChange={(e) => setForm({ ...form, password: e.target.value })}
                    className="input-field"
                  />
                </div>
              </>
            )}
            <div>
              <label className="label-text">Phone</label>
              <input
                type="text"
                value={form.phone}
                onChange={(e) => setForm({ ...form, phone: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label-text">Qualification</label>
              <input
                type="text"
                value={form.qualification}
                onChange={(e) => setForm({ ...form, qualification: e.target.value })}
                className="input-field"
                placeholder="e.g. B.Sc. Mathematics"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="label-text">Subjects (comma-separated)</label>
              <input
                type="text"
                value={form.subjectsText}
                onChange={(e) => setForm({ ...form, subjectsText: e.target.value })}
                className="input-field"
              />
            </div>
            {editing && (
              <div>
                <label className="label-text">Status</label>
                <select
                  value={form.status}
                  onChange={(e) => setForm({ ...form, status: e.target.value as VolunteerStatus })}
                  className="input-field"
                >
                  <option value="ACTIVE">ACTIVE</option>
                  <option value="ON_LEAVE">ON LEAVE</option>
                  <option value="INACTIVE">INACTIVE</option>
                </select>
              </div>
            )}
            <div className="sm:col-span-2">
              <label className="label-text">Assigned Education Centres</label>
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 mt-1">
                {centres.map((c) => (
                  <label
                    key={c.id}
                    className="flex items-center gap-2 rounded-lg border border-slate-200 px-3 py-2 text-xs cursor-pointer hover:bg-slate-50"
                  >
                    <input
                      type="checkbox"
                      checked={form.assignedCentreIds.includes(c.id)}
                      onChange={() => toggleCentre(c.id)}
                      className="rounded text-teal-600 focus:ring-teal-500"
                    />
                    <span className="font-medium text-navy-900">{c.name}</span>
                  </label>
                ))}
              </div>
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setModalOpen(false)} className="btn-secondary">Cancel</button>
            <button
              type="submit"
              disabled={createMutation.isPending || updateMutation.isPending}
              className="btn-primary"
            >
              {editing ? 'Update Volunteer' : 'Create Volunteer'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
