import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { patientApi } from '../../api/axiosInstances';
import { Patient, PagedResponse } from '../../types';
import Modal from '../../components/ui/Modal';
import Pagination from '../../components/ui/Pagination';
import Spinner from '../../components/ui/Spinner';

const emptyForm = {
  firstName: '', lastName: '', dateOfBirth: '', gender: 'MALE' as 'MALE'|'FEMALE'|'OTHER',
  phone: '', email: '', address: '', allergies: '', medicalHistory: '',
};
type FormState = typeof emptyForm;

export default function PatientsPage() {
  const qc = useQueryClient();
  const [page, setPage]           = useState(0);
  const [search, setSearch]       = useState('');
  const [searchInput, setSearchInput] = useState('');
  const [modal, setModal]         = useState<'create'|'edit'|'view'|null>(null);
  const [selected, setSelected]   = useState<Patient | null>(null);
  const [form, setForm]           = useState<FormState>(emptyForm);

  const { data, isLoading } = useQuery<PagedResponse<Patient>>({
    queryKey: ['patients', page, search],
    queryFn: () =>
      search
        ? patientApi.get('/search', { params: { q: search, page, size: 20 } }).then(r => r.data)
        : patientApi.get('', { params: { page, size: 20 } }).then(r => r.data),
  });

  const createMut = useMutation({
    mutationFn: (body: object) => patientApi.post('', body).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['patients'] }); closeModal(); },
  });

  const updateMut = useMutation({
    mutationFn: ({ id, body }: { id: number; body: object }) => patientApi.put(`/${id}`, body).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['patients'] }); closeModal(); },
  });

  const deleteMut = useMutation({
    mutationFn: (id: number) => patientApi.delete(`/${id}`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['patients'] }),
  });

  const openCreate = () => { setForm(emptyForm); setModal('create'); };
  const openEdit = (p: Patient) => {
    setSelected(p);
    setForm({ firstName: p.firstName, lastName: p.lastName, dateOfBirth: p.dateOfBirth,
      gender: p.gender ?? 'MALE', phone: p.phone ?? '', email: p.email ?? '',
      address: p.address ?? '', allergies: p.allergies ?? '', medicalHistory: p.medicalHistory ?? '' });
    setModal('edit');
  };
  const openView = (p: Patient) => { setSelected(p); setModal('view'); };
  const closeModal = () => { setModal(null); setSelected(null); };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (modal === 'create') createMut.mutate(form);
    else if (modal === 'edit' && selected) updateMut.mutate({ id: selected.id, body: form });
  };

  const f = (label: string, key: keyof FormState, type = 'text') => (
    <div>
      <label className="block text-sm font-medium text-gray-700 mb-1">{label}</label>
      <input type={type}
        className="w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
        value={form[key]} onChange={e => setForm({ ...form, [key]: e.target.value })} />
    </div>
  );

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-800">Patients</h1>
        <button onClick={openCreate} className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium hover:bg-blue-800">
          + Register Patient
        </button>
      </div>

      <form onSubmit={e => { e.preventDefault(); setSearch(searchInput); setPage(0); }} className="flex gap-2 mb-4">
        <input className="flex-1 border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
          placeholder="Search by name, phone, email…" value={searchInput}
          onChange={e => setSearchInput(e.target.value)} />
        <button type="submit" className="bg-blue-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-blue-700">Search</button>
        {search && <button type="button" onClick={() => { setSearch(''); setSearchInput(''); setPage(0); }}
          className="border px-4 py-2 rounded-lg text-sm text-gray-600 hover:bg-gray-50">Clear</button>}
      </form>

      {isLoading ? <Spinner /> : (
        <>
          <div className="bg-white rounded-xl border overflow-hidden">
            <table className="w-full text-sm">
              <thead className="bg-gray-50 border-b">
                <tr>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Name</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">DOB / Age</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Gender</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Phone</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Email</th>
                  <th className="px-4 py-3" />
                </tr>
              </thead>
              <tbody>
                {data?.content.map(p => (
                  <tr key={p.id} className="border-b last:border-0 hover:bg-gray-50">
                    <td className="px-4 py-3 font-medium text-gray-800">
                      {p.fullName ?? `${p.firstName} ${p.lastName}`}
                    </td>
                    <td className="px-4 py-3 text-gray-600">{p.dateOfBirth}{p.age != null ? ` (${p.age}y)` : ''}</td>
                    <td className="px-4 py-3 text-gray-600">{p.gender ?? '—'}</td>
                    <td className="px-4 py-3 text-gray-600">{p.phone ?? '—'}</td>
                    <td className="px-4 py-3 text-gray-600">{p.email ?? '—'}</td>
                    <td className="px-4 py-3 text-right">
                      <button onClick={() => openView(p)} className="text-gray-500 hover:underline mr-3 text-xs">View</button>
                      <button onClick={() => openEdit(p)} className="text-blue-600 hover:underline mr-3 text-xs">Edit</button>
                      <button onClick={() => { if (confirm('Delete this patient?')) deleteMut.mutate(p.id); }}
                        className="text-red-500 hover:underline text-xs">Delete</button>
                    </td>
                  </tr>
                ))}
                {data?.content.length === 0 && (
                  <tr><td colSpan={6} className="text-center py-8 text-gray-400">No patients found.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <Pagination page={page} totalPages={data?.totalPages ?? 0} onPageChange={setPage} />
        </>
      )}

      {/* Create / Edit modal */}
      <Modal open={modal === 'create' || modal === 'edit'} onClose={closeModal}
        title={modal === 'create' ? 'Register Patient' : 'Edit Patient'} size="lg">
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            {f('First Name *', 'firstName')} {f('Last Name *', 'lastName')}
          </div>
          <div className="grid grid-cols-2 gap-4">
            {f('Date of Birth *', 'dateOfBirth', 'date')}
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Gender</label>
              <select className="w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
                value={form.gender} onChange={e => setForm({ ...form, gender: e.target.value as typeof form.gender })}>
                <option value="MALE">Male</option>
                <option value="FEMALE">Female</option>
                <option value="OTHER">Other</option>
              </select>
            </div>
          </div>
          <div className="grid grid-cols-2 gap-4">
            {f('Phone', 'phone')} {f('Email', 'email', 'email')}
          </div>
          {f('Address', 'address')}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Allergies</label>
            <textarea className="w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
              rows={2} value={form.allergies} onChange={e => setForm({ ...form, allergies: e.target.value })} />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Medical History</label>
            <textarea className="w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
              rows={3} value={form.medicalHistory} onChange={e => setForm({ ...form, medicalHistory: e.target.value })} />
          </div>
          {(createMut.isError || updateMut.isError) && <p className="text-red-500 text-sm">An error occurred.</p>}
          <div className="flex justify-end gap-3 pt-2">
            <button type="button" onClick={closeModal} className="border px-4 py-2 rounded-lg text-sm text-gray-600 hover:bg-gray-50">Cancel</button>
            <button type="submit" disabled={createMut.isPending || updateMut.isPending}
              className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium disabled:opacity-50">
              {createMut.isPending || updateMut.isPending ? 'Saving…' : 'Save'}
            </button>
          </div>
        </form>
      </Modal>

      {/* View modal */}
      <Modal open={modal === 'view'} onClose={closeModal} title="Patient Details" size="md">
        {selected && (
          <div className="space-y-3 text-sm">
            {[
              ['Full Name', selected.fullName ?? `${selected.firstName} ${selected.lastName}`],
              ['Date of Birth', `${selected.dateOfBirth}${selected.age != null ? ` (${selected.age} years old)` : ''}`],
              ['Gender', selected.gender ?? '—'],
              ['Phone', selected.phone ?? '—'],
              ['Email', selected.email ?? '—'],
              ['Address', selected.address ?? '—'],
              ['Allergies', selected.allergies ?? 'None'],
              ['Medical History', selected.medicalHistory ?? 'None'],
            ].map(([label, value]) => (
              <div key={label} className="flex gap-4">
                <span className="w-36 text-gray-500 shrink-0">{label}</span>
                <span className="text-gray-800 font-medium">{value}</span>
              </div>
            ))}
          </div>
        )}
      </Modal>
    </div>
  );
}
