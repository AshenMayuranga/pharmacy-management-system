import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { inventoryApi } from '../../api/axiosInstances';
import { InventoryItem, PagedResponse } from '../../types';
import Modal from '../../components/ui/Modal';
import Badge from '../../components/ui/Badge';
import Pagination from '../../components/ui/Pagination';
import Spinner from '../../components/ui/Spinner';

type Tab = 'all' | 'low-stock' | 'expiring';

const emptyStock = { medicineId: '', batchNumber: '', quantityToAdd: '', reorderLevel: '10', expiryDate: '', manufactureDate: '', supplierId: '' };

export default function InventoryPage() {
  const qc = useQueryClient();
  const [tab, setTab]         = useState<Tab>('all');
  const [page, setPage]       = useState(0);
  const [stockModal, setStockModal] = useState(false);
  const [form, setForm]       = useState(emptyStock);

  const endpoints: Record<Tab, string> = { all: '', 'low-stock': '/low-stock', expiring: '/expiring' };

  const { data, isLoading } = useQuery<PagedResponse<InventoryItem>>({
    queryKey: ['inventory', tab, page],
    queryFn: () => inventoryApi.get(endpoints[tab], { params: { page, size: 20 } }).then(r => r.data),
  });

  const addStockMut = useMutation({
    mutationFn: (body: object) => inventoryApi.post('', body).then(r => r.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['inventory'] }); setStockModal(false); setForm(emptyStock); },
  });

  const handleAddStock = (e: React.FormEvent) => {
    e.preventDefault();
    addStockMut.mutate({
      medicineId:   parseInt(form.medicineId),
      batchNumber:  form.batchNumber,
      quantityToAdd: parseInt(form.quantityToAdd),
      reorderLevel: parseInt(form.reorderLevel),
      expiryDate:   form.expiryDate || undefined,
      manufactureDate: form.manufactureDate || undefined,
      supplierId:   form.supplierId ? parseInt(form.supplierId) : undefined,
    });
  };

  const tabBtn = (t: Tab, label: string) => (
    <button onClick={() => { setTab(t); setPage(0); }}
      className={`px-4 py-2 text-sm rounded-lg font-medium transition-colors ${tab === t ? 'bg-blue-700 text-white' : 'text-gray-600 hover:bg-gray-100'}`}>
      {label}
    </button>
  );

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-800">Inventory</h1>
        <button onClick={() => setStockModal(true)} className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium hover:bg-blue-800">
          + Add Stock
        </button>
      </div>

      <div className="flex gap-2 mb-4">
        {tabBtn('all', 'All Stock')}
        {tabBtn('low-stock', '⚠ Low Stock')}
        {tabBtn('expiring', '⏰ Expiring')}
      </div>

      {isLoading ? <Spinner /> : (
        <>
          <div className="bg-white rounded-xl border overflow-hidden">
            <table className="w-full text-sm">
              <thead className="bg-gray-50 border-b">
                <tr>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Medicine</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Batch</th>
                  <th className="text-right px-4 py-3 font-medium text-gray-600">In Stock</th>
                  <th className="text-right px-4 py-3 font-medium text-gray-600">Reorder At</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Expiry</th>
                  <th className="text-center px-4 py-3 font-medium text-gray-600">Status</th>
                </tr>
              </thead>
              <tbody>
                {data?.content.map(item => {
                  const expiring = item.daysUntilExpiry !== undefined && item.daysUntilExpiry <= 30;
                  return (
                    <tr key={item.id} className="border-b last:border-0 hover:bg-gray-50">
                      <td className="px-4 py-3 font-medium text-gray-800">
                        {item.medicineName ?? `Medicine #${item.medicineId}`}
                      </td>
                      <td className="px-4 py-3 text-gray-600 font-mono text-xs">{item.batchNumber}</td>
                      <td className={`px-4 py-3 text-right font-semibold ${item.lowStock ? 'text-red-600' : 'text-gray-800'}`}>
                        {item.quantityInStock}
                      </td>
                      <td className="px-4 py-3 text-right text-gray-500">{item.reorderLevel}</td>
                      <td className="px-4 py-3">
                        <span className={expiring ? 'text-orange-600 font-medium' : 'text-gray-600'}>
                          {item.expiryDate}
                          {item.daysUntilExpiry !== undefined && ` (${item.daysUntilExpiry}d)`}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-center">
                        <Badge label={item.lowStock ? 'LOW STOCK' : 'IN STOCK'} />
                      </td>
                    </tr>
                  );
                })}
                {data?.content.length === 0 && (
                  <tr><td colSpan={6} className="text-center py-8 text-gray-400">No items found.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <Pagination page={page} totalPages={data?.totalPages ?? 0} onPageChange={setPage} />
        </>
      )}

      <Modal open={stockModal} onClose={() => setStockModal(false)} title="Add Stock" size="md">
        <form onSubmit={handleAddStock} className="space-y-4">
          {[
            ['Medicine ID *', 'medicineId', 'number'],
            ['Batch Number *', 'batchNumber', 'text'],
            ['Quantity to Add *', 'quantityToAdd', 'number'],
            ['Reorder Level', 'reorderLevel', 'number'],
            ['Expiry Date', 'expiryDate', 'date'],
            ['Manufacture Date', 'manufactureDate', 'date'],
            ['Supplier ID', 'supplierId', 'number'],
          ].map(([label, key, type]) => (
            <div key={key}>
              <label className="block text-sm font-medium text-gray-700 mb-1">{label}</label>
              <input
                type={type}
                className="w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
                value={form[key as keyof typeof form]}
                onChange={e => setForm({ ...form, [key]: e.target.value })}
                required={label.endsWith('*')}
              />
            </div>
          ))}
          {addStockMut.isError && <p className="text-red-500 text-sm">Failed to add stock.</p>}
          <div className="flex justify-end gap-3 pt-2">
            <button type="button" onClick={() => setStockModal(false)} className="border px-4 py-2 rounded-lg text-sm text-gray-600 hover:bg-gray-50">Cancel</button>
            <button type="submit" disabled={addStockMut.isPending}
              className="bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium disabled:opacity-50">
              {addStockMut.isPending ? 'Adding…' : 'Add Stock'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
