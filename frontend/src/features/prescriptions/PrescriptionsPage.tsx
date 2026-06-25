import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { prescriptionApi } from '../../api/axiosInstances';
import { Prescription, PagedResponse } from '../../types';
import Modal from '../../components/ui/Modal';
import Badge from '../../components/ui/Badge';
import Pagination from '../../components/ui/Pagination';
import Spinner from '../../components/ui/Spinner';

type Status = 'PENDING' | 'PARTIALLY_DISPENSED' | 'DISPENSED' | 'EXPIRED' | 'CANCELLED';
const STATUSES: Status[] = ['PENDING', 'PARTIALLY_DISPENSED', 'DISPENSED', 'EXPIRED', 'CANCELLED'];

const emptyCreate = {
  patientId: '', doctorName: '', doctorLicense: '', issueDate: '', expiryDate: '', notes: '',
  items: [{ medicineId: '', quantityPrescribed: '1', dosageInstructions: '', durationDays: '' }],
};

export default function PrescriptionsPage() {
  const qc = useQueryClient();
  const [page, setPage]           = useState(0);
  const [statusFilter, setStatusFilter] = useState<Status | 'ALL'>('ALL');
  const [modal, setModal]         = useState<'create' | 'dispense' | 'view' | null>(null);
  const [selected, setSelected]   = useState<Prescription | null>(null);
  const [createForm, setCreateForm] = useState(emptyCreate);
  const [dispenseItems, setDispenseItems] = useState<{ medicineId: string; quantityToDispense: string }[]>([]);

  const { data, isLoading } = useQuery<PagedResponse<Prescription>>({
    queryKey: ['prescriptions', page, statusFilter],
    queryFn: () => {
      const params = { page, size: 20 };
      return statusFilter === 'ALL'
        ? prescriptionApi.get('', { params }).then(r => r.data)
        : prescriptionApi.get(`/status/${statusFilter}`, { params }).then(r => r.data);
    },
  });

  const createMut = useMutation({
    mutationFn: (body: object) => prescriptionApi.post('', body).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['prescriptions'] }); setModal(null); setCreateForm(emptyCreate); },
  });

  const dispenseMut = useMutation({
    mutationFn: ({ id, items }: { id: number; items: object[] }) =>
      prescriptionApi.put(`/${id}/dispense`, { items }).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['prescriptions'] }); setModal(null); },
  });

  const cancelMut = useMutation({
    mutationFn: (id: number) => prescriptionApi.put(`/${id}/cancel`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['prescriptions'] }),
  });

  const openDispense = (p: Prescription) => {
    setSelected(p);
    setDispenseItems(p.items
      .filter(i => !i.fullyDispensed)
      .map(i => ({ medicineId: String(i.medicineId), quantityToDispense: String(i.quantityRemaining ?? 1) })));
    setModal('dispense');
  };

  const addItem = () => setCreateForm(f => ({
    ...f, items: [...f.items, { medicineId: '', quantityPrescribed: '1', dosageInstructions: '', durationDays: '' }],
  }));

  const removeItem = (idx: number) => setCreateForm(f => ({ ...f, items: f.items.filter((_, i) => i !== idx) }));

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault();
    createMut.mutate({
      patientId:    parseInt(createForm.patientId),
      doctorName:   createForm.doctorName,
      doctorLicense: createForm.doctorLicense || undefined,
      issueDate:    createForm.issueDate,
      expiryDate:   createForm.expiryDate || undefined,
      notes:        createForm.notes || undefined,
      items: createForm.items.map(i => ({
        medicineId:          parseInt(i.medicineId),
        quantityPrescribed:  parseInt(i.quantityPrescribed),
        dosageInstructions:  i.dosageInstructions || undefined,
        durationDays:        i.durationDays ? parseInt(i.durationDays) : undefined,
      })),
    });
  };

  const handleDispense = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selected) return;
    dispenseMut.mutate({
      id: selected.id,
      items: dispenseItems.map(i => ({
        medicineId:         parseInt(i.medicineId),
        quantityToDispense: parseInt(i.quantityToDispense),
      })),
    });
  };

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-800">Prescriptions</h1>
        <button onClick={() => setModal('create')}
          className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium hover:bg-blue-800">
          + New Prescription
        </button>
      </div>

      {/* Status filter */}
      <div className="flex gap-2 mb-4 flex-wrap">
        {(['ALL', ...STATUSES] as const).map(s => (
          <button key={s} onClick={() => { setStatusFilter(s); setPage(0); }}
            className={`px-3 py-1 text-xs rounded-full border font-medium transition-colors ${
              statusFilter === s ? 'bg-blue-700 text-white border-blue-700' : 'text-gray-600 hover:bg-gray-100'}`}>
            {s.replace('_', ' ')}
          </button>
        ))}
      </div>

      {isLoading ? <Spinner /> : (
        <>
          <div className="bg-white rounded-xl border overflow-hidden">
            <table className="w-full text-sm">
              <thead className="bg-gray-50 border-b">
                <tr>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Patient</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Doctor</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Issued</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Expires</th>
                  <th className="text-center px-4 py-3 font-medium text-gray-600">Status</th>
                  <th className="px-4 py-3" />
                </tr>
              </thead>
              <tbody>
                {data?.content.map(p => (
                  <tr key={p.id} className="border-b last:border-0 hover:bg-gray-50">
                    <td className="px-4 py-3 font-medium text-gray-800">{p.patientName ?? `Patient #${p.patientId}`}</td>
                    <td className="px-4 py-3 text-gray-600">{p.doctorName}</td>
                    <td className="px-4 py-3 text-gray-600">{p.issueDate}</td>
                    <td className="px-4 py-3 text-gray-600">{p.expiryDate ?? '—'}</td>
                    <td className="px-4 py-3 text-center"><Badge label={p.status} /></td>
                    <td className="px-4 py-3 text-right">
                      <button onClick={() => { setSelected(p); setModal('view'); }}
                        className="text-gray-500 hover:underline mr-3 text-xs">View</button>
                      {(p.status === 'PENDING' || p.status === 'PARTIALLY_DISPENSED') && (
                        <button onClick={() => openDispense(p)}
                          className="text-green-600 hover:underline mr-3 text-xs">Dispense</button>
                      )}
                      {(p.status === 'PENDING' || p.status === 'PARTIALLY_DISPENSED') && (
                        <button onClick={() => { if (confirm('Cancel this prescription?')) cancelMut.mutate(p.id); }}
                          className="text-red-500 hover:underline text-xs">Cancel</button>
                      )}
                    </td>
                  </tr>
                ))}
                {data?.content.length === 0 && (
                  <tr><td colSpan={6} className="text-center py-8 text-gray-400">No prescriptions found.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <Pagination page={page} totalPages={data?.totalPages ?? 0} onPageChange={setPage} />
        </>
      )}

      {/* Create modal */}
      <Modal open={modal === 'create'} onClose={() => setModal(null)} title="New Prescription" size="xl">
        <form onSubmit={handleCreate} className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Patient ID *</label>
              <input type="number" required className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                value={createForm.patientId} onChange={e => setCreateForm(f => ({ ...f, patientId: e.target.value }))} />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Doctor Name *</label>
              <input type="text" required className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                value={createForm.doctorName} onChange={e => setCreateForm(f => ({ ...f, doctorName: e.target.value }))} />
            </div>
          </div>
          <div className="grid grid-cols-3 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">License #</label>
              <input type="text" className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                value={createForm.doctorLicense} onChange={e => setCreateForm(f => ({ ...f, doctorLicense: e.target.value }))} />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Issue Date *</label>
              <input type="date" required className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                value={createForm.issueDate} onChange={e => setCreateForm(f => ({ ...f, issueDate: e.target.value }))} />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Expiry Date</label>
              <input type="date" className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                value={createForm.expiryDate} onChange={e => setCreateForm(f => ({ ...f, expiryDate: e.target.value }))} />
            </div>
          </div>

          <div>
            <div className="flex justify-between items-center mb-2">
              <label className="text-sm font-medium text-gray-700">Items *</label>
              <button type="button" onClick={addItem} className="text-blue-600 text-xs hover:underline">+ Add Item</button>
            </div>
            {createForm.items.map((item, idx) => (
              <div key={idx} className="grid grid-cols-4 gap-2 mb-2 items-end">
                <div>
                  <label className="block text-xs text-gray-600 mb-1">Medicine ID</label>
                  <input type="number" required className="w-full border rounded px-2 py-1.5 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                    value={item.medicineId} onChange={e => setCreateForm(f => ({ ...f, items: f.items.map((it, i) => i===idx ? {...it, medicineId: e.target.value} : it) }))} />
                </div>
                <div>
                  <label className="block text-xs text-gray-600 mb-1">Qty</label>
                  <input type="number" min="1" required className="w-full border rounded px-2 py-1.5 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                    value={item.quantityPrescribed} onChange={e => setCreateForm(f => ({ ...f, items: f.items.map((it, i) => i===idx ? {...it, quantityPrescribed: e.target.value} : it) }))} />
                </div>
                <div>
                  <label className="block text-xs text-gray-600 mb-1">Instructions</label>
                  <input type="text" className="w-full border rounded px-2 py-1.5 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                    value={item.dosageInstructions} onChange={e => setCreateForm(f => ({ ...f, items: f.items.map((it, i) => i===idx ? {...it, dosageInstructions: e.target.value} : it) }))} />
                </div>
                <button type="button" onClick={() => removeItem(idx)} className="text-red-400 hover:text-red-600 text-sm pb-1">✕</button>
              </div>
            ))}
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Notes</label>
            <textarea rows={2} className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
              value={createForm.notes} onChange={e => setCreateForm(f => ({ ...f, notes: e.target.value }))} />
          </div>

          {createMut.isError && <p className="text-red-500 text-sm">Failed to create prescription.</p>}
          <div className="flex justify-end gap-3 pt-2">
            <button type="button" onClick={() => setModal(null)} className="border px-4 py-2 rounded-lg text-sm text-gray-600 hover:bg-gray-50">Cancel</button>
            <button type="submit" disabled={createMut.isPending}
              className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium disabled:opacity-50">
              {createMut.isPending ? 'Saving…' : 'Create'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Dispense modal */}
      <Modal open={modal === 'dispense'} onClose={() => setModal(null)} title="Dispense Medicines" size="md">
        <form onSubmit={handleDispense} className="space-y-4">
          <p className="text-sm text-gray-600">Prescription #{selected?.id} — {selected?.patientName}</p>
          {dispenseItems.map((item, idx) => (
            <div key={idx} className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs text-gray-600 mb-1">Medicine ID</label>
                <input type="number" readOnly className="w-full border rounded px-3 py-2 text-sm bg-gray-50"
                  value={item.medicineId} />
              </div>
              <div>
                <label className="block text-xs text-gray-600 mb-1">Qty to Dispense</label>
                <input type="number" min="1" required className="w-full border rounded px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                  value={item.quantityToDispense}
                  onChange={e => setDispenseItems(items => items.map((it, i) => i===idx ? {...it, quantityToDispense: e.target.value} : it))} />
              </div>
            </div>
          ))}
          {dispenseMut.isError && <p className="text-red-500 text-sm">Failed to dispense.</p>}
          <div className="flex justify-end gap-3 pt-2">
            <button type="button" onClick={() => setModal(null)} className="border px-4 py-2 rounded-lg text-sm text-gray-600">Cancel</button>
            <button type="submit" disabled={dispenseMut.isPending}
              className="bg-green-600 text-white px-4 py-2 rounded-lg text-sm font-medium disabled:opacity-50">
              {dispenseMut.isPending ? 'Dispensing…' : 'Dispense'}
            </button>
          </div>
        </form>
      </Modal>

      {/* View modal */}
      <Modal open={modal === 'view'} onClose={() => setModal(null)} title="Prescription Details" size="lg">
        {selected && (
          <div className="space-y-4 text-sm">
            <div className="grid grid-cols-2 gap-3">
              {[['Patient', selected.patientName ?? `#${selected.patientId}`], ['Doctor', selected.doctorName],
                ['Issue Date', selected.issueDate], ['Expiry', selected.expiryDate ?? '—'],
                ['Status', ''], ['Allergies', selected.patientAllergies ?? 'None']].map(([k, v]) =>
                <div key={k}><span className="text-gray-500">{k}: </span>
                  {k === 'Status' ? <Badge label={selected.status} /> : <span className="font-medium">{v}</span>}
                </div>
              )}
            </div>
            <div>
              <p className="font-medium text-gray-700 mb-2">Items</p>
              <table className="w-full text-xs border rounded overflow-hidden">
                <thead className="bg-gray-50"><tr>
                  <th className="text-left px-3 py-2">Medicine</th>
                  <th className="text-right px-3 py-2">Prescribed</th>
                  <th className="text-right px-3 py-2">Dispensed</th>
                  <th className="text-left px-3 py-2">Instructions</th>
                </tr></thead>
                <tbody>
                  {selected.items.map(item => (
                    <tr key={item.id} className="border-t">
                      <td className="px-3 py-2">{item.medicineName ?? `#${item.medicineId}`}</td>
                      <td className="px-3 py-2 text-right">{item.quantityPrescribed}</td>
                      <td className="px-3 py-2 text-right">{item.quantityDispensed}</td>
                      <td className="px-3 py-2">{item.dosageInstructions ?? '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
