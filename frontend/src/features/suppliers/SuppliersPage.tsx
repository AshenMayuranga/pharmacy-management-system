import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { supplierApi } from '../../api/axiosInstances';
import { Supplier, PurchaseOrder, PagedResponse } from '../../types';
import Modal from '../../components/ui/Modal';
import Badge from '../../components/ui/Badge';
import Pagination from '../../components/ui/Pagination';
import Spinner from '../../components/ui/Spinner';

type Tab = 'suppliers' | 'orders';

const emptySupplier = { name: '', contactPerson: '', email: '', phone: '', address: '', licenseNumber: '' };
const emptyOrder = {
  supplierId: '', expectedDeliveryDate: '', notes: '',
  items: [{ medicineId: '', quantityOrdered: '1', unitCost: '' }],
};

export default function SuppliersPage() {
  const qc = useQueryClient();
  const [tab, setTab]             = useState<Tab>('suppliers');
  const [supPage, setSupPage]     = useState(0);
  const [poPage, setPoPage]       = useState(0);
  const [supModal, setSupModal]   = useState<'create'|'edit'|null>(null);
  const [poModal, setPoModal]     = useState<'create'|'view'|'receive'|null>(null);
  const [selSup, setSelSup]       = useState<Supplier|null>(null);
  const [selPo, setSelPo]         = useState<PurchaseOrder|null>(null);
  const [supForm, setSupForm]     = useState(emptySupplier);
  const [poForm, setPoForm]       = useState(emptyOrder);
  const [receiveItems, setReceiveItems] = useState<{purchaseOrderItemId:string;quantityReceived:string;batchNumber:string;expiryDate:string}[]>([]);

  const { data: supData, isLoading: supLoading } = useQuery<PagedResponse<Supplier>>({
    queryKey: ['suppliers', supPage],
    queryFn: () => supplierApi.get('', { params: { page: supPage, size: 20 } }).then(r => r.data),
    enabled: tab === 'suppliers',
  });

  const { data: poData, isLoading: poLoading } = useQuery<PagedResponse<PurchaseOrder>>({
    queryKey: ['purchase-orders', poPage],
    queryFn: () => supplierApi.get('/purchase-orders', { params: { page: poPage, size: 20 } }).then(r => r.data),
    enabled: tab === 'orders',
  });

  const createSupMut = useMutation({
    mutationFn: (body: object) => supplierApi.post('', body).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['suppliers'] }); setSupModal(null); setSupForm(emptySupplier); },
  });

  const updateSupMut = useMutation({
    mutationFn: ({ id, body }: { id: number; body: object }) => supplierApi.put(`/${id}`, body).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['suppliers'] }); setSupModal(null); },
  });

  const deactivateMut = useMutation({
    mutationFn: (id: number) => supplierApi.delete(`/${id}`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['suppliers'] }),
  });

  const createPoMut = useMutation({
    mutationFn: (body: object) => supplierApi.post('/purchase-orders', body).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['purchase-orders'] }); setPoModal(null); setPoForm(emptyOrder); },
  });

  const approveMut = useMutation({
    mutationFn: (id: number) => supplierApi.put(`/purchase-orders/${id}/approve`).then(r => r.data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['purchase-orders'] }),
  });

  const receiveMut = useMutation({
    mutationFn: ({ id, items }: { id: number; items: object[] }) =>
      supplierApi.put(`/purchase-orders/${id}/receive`, { items }).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['purchase-orders'] }); setPoModal(null); },
  });

  const cancelPoMut = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) =>
      supplierApi.put(`/purchase-orders/${id}/cancel`, { reason }).then(r => r.data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['purchase-orders'] }),
  });

  const openEditSup = (s: Supplier) => {
    setSelSup(s);
    setSupForm({ name: s.name, contactPerson: s.contactPerson??'', email: s.email??'',
      phone: s.phone, address: s.address??'', licenseNumber: s.licenseNumber??'' });
    setSupModal('edit');
  };

  const openReceive = (po: PurchaseOrder) => {
    setSelPo(po);
    setReceiveItems(po.items.map(i => ({
      purchaseOrderItemId: String(i.id),
      quantityReceived: String(i.quantityOrdered),
      batchNumber: '', expiryDate: '',
    })));
    setPoModal('receive');
  };

  const handleSupSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (supModal === 'create') createSupMut.mutate(supForm);
    else if (supModal === 'edit' && selSup) updateSupMut.mutate({ id: selSup.id, body: supForm });
  };

  const handlePoSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    createPoMut.mutate({
      supplierId: parseInt(poForm.supplierId),
      expectedDeliveryDate: poForm.expectedDeliveryDate || undefined,
      notes: poForm.notes || undefined,
      items: poForm.items.map(i => ({
        medicineId: parseInt(i.medicineId),
        quantityOrdered: parseInt(i.quantityOrdered),
        unitCost: parseFloat(i.unitCost),
      })),
    });
  };

  const handleReceive = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selPo) return;
    receiveMut.mutate({ id: selPo.id, items: receiveItems.map(i => ({
      purchaseOrderItemId: parseInt(i.purchaseOrderItemId),
      quantityReceived: parseInt(i.quantityReceived),
      batchNumber: i.batchNumber,
      expiryDate: i.expiryDate,
      reorderLevel: 10,
    })) });
  };

  const tabBtn = (t: Tab, label: string) => (
    <button onClick={() => setTab(t)}
      className={`px-5 py-2 text-sm font-medium border-b-2 transition-colors ${tab===t ? 'border-blue-600 text-blue-700' : 'border-transparent text-gray-500 hover:text-gray-700'}`}>
      {label}
    </button>
  );

  const sf = (label: string, key: keyof typeof supForm, type = 'text') => (
    <div>
      <label className="block text-sm font-medium text-gray-700 mb-1">{label}</label>
      <input type={type} className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
        value={supForm[key]} onChange={e => setSupForm(f => ({ ...f, [key]: e.target.value }))} />
    </div>
  );

  return (
    <div>
      <div className="flex items-center justify-between mb-4">
        <h1 className="text-2xl font-bold text-gray-800">Suppliers</h1>
        <div className="flex gap-2">
          {tab === 'suppliers' && (
            <button onClick={() => { setSupForm(emptySupplier); setSupModal('create'); }}
              className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium hover:bg-blue-800">+ Add Supplier</button>
          )}
          {tab === 'orders' && (
            <button onClick={() => { setPoForm(emptyOrder); setPoModal('create'); }}
              className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium hover:bg-blue-800">+ New Order</button>
          )}
        </div>
      </div>

      <div className="flex gap-0 border-b mb-6">
        {tabBtn('suppliers', 'Suppliers')}
        {tabBtn('orders', 'Purchase Orders')}
      </div>

      {/* Suppliers tab */}
      {tab === 'suppliers' && (
        supLoading ? <Spinner /> : (
          <>
            <div className="bg-white rounded-xl border overflow-hidden">
              <table className="w-full text-sm">
                <thead className="bg-gray-50 border-b">
                  <tr>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Name</th>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Contact</th>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Phone</th>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Email</th>
                    <th className="text-center px-4 py-3 font-medium text-gray-600">Status</th>
                    <th className="px-4 py-3" />
                  </tr>
                </thead>
                <tbody>
                  {supData?.content.map(s => (
                    <tr key={s.id} className="border-b last:border-0 hover:bg-gray-50">
                      <td className="px-4 py-3 font-medium text-gray-800">{s.name}</td>
                      <td className="px-4 py-3 text-gray-600">{s.contactPerson ?? '—'}</td>
                      <td className="px-4 py-3 text-gray-600">{s.phone}</td>
                      <td className="px-4 py-3 text-gray-600">{s.email ?? '—'}</td>
                      <td className="px-4 py-3 text-center"><Badge label={s.active ? 'active' : 'inactive'} /></td>
                      <td className="px-4 py-3 text-right">
                        <button onClick={() => openEditSup(s)} className="text-blue-600 hover:underline text-xs mr-3">Edit</button>
                        {s.active && (
                          <button onClick={() => { if (confirm('Deactivate supplier?')) deactivateMut.mutate(s.id); }}
                            className="text-red-500 hover:underline text-xs">Deactivate</button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {supData?.content.length === 0 && (
                    <tr><td colSpan={6} className="text-center py-8 text-gray-400">No suppliers found.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
            <Pagination page={supPage} totalPages={supData?.totalPages ?? 0} onPageChange={setSupPage} />
          </>
        )
      )}

      {/* Purchase Orders tab */}
      {tab === 'orders' && (
        poLoading ? <Spinner /> : (
          <>
            <div className="bg-white rounded-xl border overflow-hidden">
              <table className="w-full text-sm">
                <thead className="bg-gray-50 border-b">
                  <tr>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Order #</th>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Supplier</th>
                    <th className="text-right px-4 py-3 font-medium text-gray-600">Total</th>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Expected</th>
                    <th className="text-center px-4 py-3 font-medium text-gray-600">Status</th>
                    <th className="px-4 py-3" />
                  </tr>
                </thead>
                <tbody>
                  {poData?.content.map(po => (
                    <tr key={po.id} className="border-b last:border-0 hover:bg-gray-50">
                      <td className="px-4 py-3 font-mono text-xs text-blue-700">{po.orderNumber}</td>
                      <td className="px-4 py-3 font-medium text-gray-800">{po.supplierName ?? `#${po.supplierId}`}</td>
                      <td className="px-4 py-3 text-right font-medium">${Number(po.totalAmount).toFixed(2)}</td>
                      <td className="px-4 py-3 text-gray-600">{po.expectedDeliveryDate ?? '—'}</td>
                      <td className="px-4 py-3 text-center"><Badge label={po.status} /></td>
                      <td className="px-4 py-3 text-right">
                        <button onClick={() => { setSelPo(po); setPoModal('view'); }}
                          className="text-gray-500 hover:underline text-xs mr-2">View</button>
                        {po.status === 'PENDING' && (
                          <button onClick={() => approveMut.mutate(po.id)}
                            className="text-blue-600 hover:underline text-xs mr-2">Approve</button>
                        )}
                        {po.status === 'APPROVED' && (
                          <button onClick={() => openReceive(po)}
                            className="text-green-600 hover:underline text-xs mr-2">Receive</button>
                        )}
                        {(po.status === 'PENDING' || po.status === 'APPROVED') && (
                          <button onClick={() => { const r = prompt('Reason?'); if (r) cancelPoMut.mutate({ id: po.id, reason: r }); }}
                            className="text-red-500 hover:underline text-xs">Cancel</button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {poData?.content.length === 0 && (
                    <tr><td colSpan={6} className="text-center py-8 text-gray-400">No purchase orders.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
            <Pagination page={poPage} totalPages={poData?.totalPages ?? 0} onPageChange={setPoPage} />
          </>
        )
      )}

      {/* Supplier create/edit modal */}
      <Modal open={supModal !== null} onClose={() => setSupModal(null)}
        title={supModal === 'create' ? 'Add Supplier' : 'Edit Supplier'} size="md">
        <form onSubmit={handleSupSubmit} className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            {sf('Name *', 'name')} {sf('Contact Person', 'contactPerson')}
          </div>
          <div className="grid grid-cols-2 gap-4">
            {sf('Phone *', 'phone')} {sf('Email', 'email', 'email')}
          </div>
          {sf('Address', 'address')}
          {sf('License Number', 'licenseNumber')}
          {(createSupMut.isError || updateSupMut.isError) && <p className="text-red-500 text-sm">An error occurred.</p>}
          <div className="flex justify-end gap-3 pt-2">
            <button type="button" onClick={() => setSupModal(null)} className="border px-4 py-2 rounded-lg text-sm text-gray-600">Cancel</button>
            <button type="submit" disabled={createSupMut.isPending || updateSupMut.isPending}
              className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium disabled:opacity-50">
              {createSupMut.isPending || updateSupMut.isPending ? 'Saving…' : 'Save'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Create PO modal */}
      <Modal open={poModal === 'create'} onClose={() => setPoModal(null)} title="New Purchase Order" size="lg">
        <form onSubmit={handlePoSubmit} className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Supplier ID *</label>
              <input type="number" required className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                value={poForm.supplierId} onChange={e => setPoForm(f => ({ ...f, supplierId: e.target.value }))} />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Expected Delivery</label>
              <input type="date" className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                value={poForm.expectedDeliveryDate} onChange={e => setPoForm(f => ({ ...f, expectedDeliveryDate: e.target.value }))} />
            </div>
          </div>

          <div>
            <div className="flex justify-between mb-2">
              <label className="text-sm font-medium text-gray-700">Items *</label>
              <button type="button" onClick={() => setPoForm(f => ({ ...f, items: [...f.items, { medicineId:'', quantityOrdered:'1', unitCost:'' }] }))}
                className="text-blue-600 text-xs hover:underline">+ Add Item</button>
            </div>
            {poForm.items.map((item, idx) => (
              <div key={idx} className="grid grid-cols-4 gap-2 mb-2 items-end">
                {[['Med ID', 'medicineId', 'number'], ['Qty', 'quantityOrdered', 'number'], ['Unit Cost', 'unitCost', 'number']].map(([label, key, type]) => (
                  <div key={key}>
                    <label className="block text-xs text-gray-600 mb-1">{label}</label>
                    <input type={type} required className="w-full border rounded px-2 py-1.5 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                      value={item[key as keyof typeof item]}
                      onChange={e => setPoForm(f => ({ ...f, items: f.items.map((it, i) => i===idx ? {...it, [key]: e.target.value} : it) }))} />
                  </div>
                ))}
                <button type="button" onClick={() => setPoForm(f => ({ ...f, items: f.items.filter((_, i) => i!==idx) }))}
                  className="text-red-400 hover:text-red-600 pb-1">✕</button>
              </div>
            ))}
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Notes</label>
            <textarea rows={2} className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
              value={poForm.notes} onChange={e => setPoForm(f => ({ ...f, notes: e.target.value }))} />
          </div>

          {createPoMut.isError && <p className="text-red-500 text-sm">Failed to create order.</p>}
          <div className="flex justify-end gap-3 pt-2">
            <button type="button" onClick={() => setPoModal(null)} className="border px-4 py-2 rounded-lg text-sm text-gray-600">Cancel</button>
            <button type="submit" disabled={createPoMut.isPending}
              className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium disabled:opacity-50">
              {createPoMut.isPending ? 'Creating…' : 'Create Order'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Receive PO modal */}
      <Modal open={poModal === 'receive'} onClose={() => setPoModal(null)} title="Receive Stock" size="lg">
        <form onSubmit={handleReceive} className="space-y-4">
          <p className="text-sm text-gray-600">Order {selPo?.orderNumber} — {selPo?.supplierName}</p>
          {receiveItems.map((item, idx) => (
            <div key={idx} className="border rounded-lg p-3 space-y-3">
              <p className="text-xs font-medium text-gray-600">Item #{item.purchaseOrderItemId}</p>
              <div className="grid grid-cols-2 gap-3">
                {[['Batch Number *', 'batchNumber', 'text'], ['Expiry Date *', 'expiryDate', 'date'],
                  ['Qty Received *', 'quantityReceived', 'number']].map(([label, key, type]) => (
                  <div key={key}>
                    <label className="block text-xs text-gray-600 mb-1">{label}</label>
                    <input type={type} required className="w-full border rounded px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                      value={item[key as keyof typeof item]}
                      onChange={e => setReceiveItems(items => items.map((it, i) => i===idx ? {...it, [key]: e.target.value} : it))} />
                  </div>
                ))}
              </div>
            </div>
          ))}
          {receiveMut.isError && <p className="text-red-500 text-sm">Failed to receive stock.</p>}
          <div className="flex justify-end gap-3 pt-2">
            <button type="button" onClick={() => setPoModal(null)} className="border px-4 py-2 rounded-lg text-sm text-gray-600">Cancel</button>
            <button type="submit" disabled={receiveMut.isPending}
              className="bg-green-600 text-white px-4 py-2 rounded-lg text-sm font-medium disabled:opacity-50">
              {receiveMut.isPending ? 'Receiving…' : 'Confirm Receipt'}
            </button>
          </div>
        </form>
      </Modal>

      {/* View PO modal */}
      <Modal open={poModal === 'view'} onClose={() => setPoModal(null)} title="Purchase Order Details" size="lg">
        {selPo && (
          <div className="space-y-4 text-sm">
            <div className="grid grid-cols-2 gap-2">
              {[['Order #', selPo.orderNumber], ['Supplier', selPo.supplierName ?? `#${selPo.supplierId}`],
                ['Total', `$${Number(selPo.totalAmount).toFixed(2)}`], ['Expected', selPo.expectedDeliveryDate ?? '—'],
                ['Received', selPo.receivedDate ?? '—'], ['Status', '']].map(([k, v]) => (
                <div key={k}><span className="text-gray-500">{k}: </span>
                  {k === 'Status' ? <Badge label={selPo.status} /> : <span className="font-medium">{v}</span>}
                </div>
              ))}
            </div>
            <table className="w-full text-xs border rounded overflow-hidden">
              <thead className="bg-gray-50"><tr>
                <th className="text-left px-3 py-2">Medicine ID</th>
                <th className="text-right px-3 py-2">Ordered</th>
                <th className="text-right px-3 py-2">Received</th>
                <th className="text-right px-3 py-2">Unit Cost</th>
                <th className="text-right px-3 py-2">Total</th>
              </tr></thead>
              <tbody>
                {selPo.items.map(item => (
                  <tr key={item.id} className="border-t">
                    <td className="px-3 py-2">{item.medicineName ?? `#${item.medicineId}`}</td>
                    <td className="px-3 py-2 text-right">{item.quantityOrdered}</td>
                    <td className="px-3 py-2 text-right">{item.quantityReceived ?? '—'}</td>
                    <td className="px-3 py-2 text-right">${Number(item.unitCost).toFixed(2)}</td>
                    <td className="px-3 py-2 text-right">${Number(item.lineTotal).toFixed(2)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            {selPo.notes && <p className="text-gray-600 text-xs">Notes: {selPo.notes}</p>}
          </div>
        )}
      </Modal>
    </div>
  );
}
