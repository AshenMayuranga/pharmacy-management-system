import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { medicineApi } from '../../api/axiosInstances';
import { Medicine, PagedResponse } from '../../types';
import Modal from '../../components/ui/Modal';
import Badge from '../../components/ui/Badge';
import Pagination from '../../components/ui/Pagination';
import Spinner from '../../components/ui/Spinner';

const emptyForm = {
  name: '', genericName: '', brand: '', category: '', dosageForm: '',
  strength: '', description: '', manufacturer: '', unitPrice: '',
  requiresPrescription: false,
};

type FormState = typeof emptyForm;

function MedicineForm({ form, onChange }: { form: FormState; onChange: (f: FormState) => void }) {
  const field = (label: string, key: keyof FormState, type = 'text', required = false) => (
    <div>
      <label className="block text-sm font-medium text-gray-700 mb-1">{label}{required && ' *'}</label>
      <input
        type={type}
        className="w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
        value={String(form[key])}
        onChange={e => onChange({ ...form, [key]: type === 'number' ? e.target.value : e.target.value })}
        required={required}
      />
    </div>
  );

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-2 gap-4">
        {field('Medicine Name', 'name', 'text', true)}
        {field('Generic Name', 'genericName', 'text', true)}
      </div>
      <div className="grid grid-cols-2 gap-4">
        {field('Brand', 'brand')}
        {field('Category', 'category', 'text', true)}
      </div>
      <div className="grid grid-cols-2 gap-4">
        {field('Dosage Form', 'dosageForm', 'text', true)}
        {field('Strength', 'strength')}
      </div>
      <div className="grid grid-cols-2 gap-4">
        {field('Manufacturer', 'manufacturer')}
        {field('Unit Price ($)', 'unitPrice', 'number', true)}
      </div>
      {field('Description', 'description')}
      <label className="flex items-center gap-2 text-sm">
        <input
          type="checkbox"
          checked={form.requiresPrescription as boolean}
          onChange={e => onChange({ ...form, requiresPrescription: e.target.checked })}
        />
        Requires Prescription
      </label>
    </div>
  );
}

export default function MedicinesPage() {
  const qc = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [searchInput, setSearchInput] = useState('');
  const [modal, setModal] = useState<'create' | 'edit' | null>(null);
  const [selected, setSelected] = useState<Medicine | null>(null);
  const [form, setForm] = useState<FormState>(emptyForm);

  const { data, isLoading } = useQuery<PagedResponse<Medicine>>({
    queryKey: ['medicines', page, search],
    queryFn: () =>
      search
        ? medicineApi.get('', { params: { q: search, page, size: 20 } }).then(r => r.data)
        : medicineApi.get('', { params: { page, size: 20 } }).then(r => r.data),
  });

  const createMut = useMutation({
    mutationFn: (body: object) => medicineApi.post('', body).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['medicines'] }); closeModal(); },
  });

  const updateMut = useMutation({
    mutationFn: ({ id, body }: { id: number; body: object }) => medicineApi.put(`/${id}`, body).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['medicines'] }); closeModal(); },
  });

  const deleteMut = useMutation({
    mutationFn: (id: number) => medicineApi.delete(`/${id}`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['medicines'] }),
  });

  const openCreate = () => { setForm(emptyForm); setModal('create'); };
  const openEdit   = (m: Medicine) => {
    setSelected(m);
    setForm({ name: m.name, genericName: m.genericName, brand: m.brand ?? '', category: m.category,
      dosageForm: m.dosageForm, strength: m.strength ?? '', description: m.description ?? '',
      manufacturer: m.manufacturer ?? '', unitPrice: String(m.unitPrice),
      requiresPrescription: m.requiresPrescription });
    setModal('edit');
  };
  const closeModal = () => { setModal(null); setSelected(null); };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const body = { ...form, unitPrice: parseFloat(form.unitPrice as string) };
    if (modal === 'create') createMut.mutate(body);
    else if (modal === 'edit' && selected) updateMut.mutate({ id: selected.id, body });
  };

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    setSearch(searchInput);
    setPage(0);
  };

  const isPending = createMut.isPending || updateMut.isPending;

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-800">Medicines</h1>
        <button onClick={openCreate} className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium hover:bg-blue-800">
          + Add Medicine
        </button>
      </div>

      <form onSubmit={handleSearch} className="flex gap-2 mb-4">
        <input
          className="flex-1 border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
          placeholder="Search by name, generic name, brand…"
          value={searchInput}
          onChange={e => setSearchInput(e.target.value)}
        />
        <button type="submit" className="bg-blue-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-blue-700">Search</button>
        {search && (
          <button type="button" onClick={() => { setSearch(''); setSearchInput(''); setPage(0); }}
            className="border px-4 py-2 rounded-lg text-sm text-gray-600 hover:bg-gray-50">Clear</button>
        )}
      </form>

      {isLoading ? <Spinner /> : (
        <>
          <div className="bg-white rounded-xl border overflow-hidden">
            <table className="w-full text-sm">
              <thead className="bg-gray-50 border-b">
                <tr>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Name</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Generic</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Category</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Form</th>
                  <th className="text-right px-4 py-3 font-medium text-gray-600">Price</th>
                  <th className="text-center px-4 py-3 font-medium text-gray-600">Rx</th>
                  <th className="text-center px-4 py-3 font-medium text-gray-600">Status</th>
                  <th className="px-4 py-3" />
                </tr>
              </thead>
              <tbody>
                {data?.content.map(m => (
                  <tr key={m.id} className="border-b last:border-0 hover:bg-gray-50">
                    <td className="px-4 py-3 font-medium text-gray-800">{m.name}</td>
                    <td className="px-4 py-3 text-gray-600">{m.genericName}</td>
                    <td className="px-4 py-3 text-gray-600">{m.category}</td>
                    <td className="px-4 py-3 text-gray-600">{m.dosageForm}{m.strength ? ` ${m.strength}` : ''}</td>
                    <td className="px-4 py-3 text-right font-medium">${m.unitPrice.toFixed(2)}</td>
                    <td className="px-4 py-3 text-center">{m.requiresPrescription ? '✓' : '—'}</td>
                    <td className="px-4 py-3 text-center">
                      <Badge label={m.active ? 'active' : 'inactive'} />
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button onClick={() => openEdit(m)} className="text-blue-600 hover:underline mr-3 text-xs">Edit</button>
                      {m.active && (
                        <button onClick={() => deleteMut.mutate(m.id)}
                          className="text-red-500 hover:underline text-xs">Deactivate</button>
                      )}
                    </td>
                  </tr>
                ))}
                {data?.content.length === 0 && (
                  <tr><td colSpan={8} className="text-center py-8 text-gray-400">No medicines found.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <Pagination page={page} totalPages={data?.totalPages ?? 0} onPageChange={setPage} />
        </>
      )}

      <Modal open={modal !== null} onClose={closeModal} title={modal === 'create' ? 'Add Medicine' : 'Edit Medicine'} size="lg">
        <form onSubmit={handleSubmit} className="space-y-4">
          <MedicineForm form={form} onChange={setForm} />
          {(createMut.isError || updateMut.isError) && (
            <p className="text-red-500 text-sm">An error occurred. Please try again.</p>
          )}
          <div className="flex justify-end gap-3 pt-2">
            <button type="button" onClick={closeModal} className="border px-4 py-2 rounded-lg text-sm text-gray-600 hover:bg-gray-50">Cancel</button>
            <button type="submit" disabled={isPending}
              className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium hover:bg-blue-800 disabled:opacity-50">
              {isPending ? 'Saving…' : 'Save'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
