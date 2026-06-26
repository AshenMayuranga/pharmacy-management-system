import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { salesApi, medicineApi } from '../../api/axiosInstances';
import { Sale, Medicine, PagedResponse } from '../../types';
import { useSelector } from 'react-redux';
import { RootState } from '../../store';
import Modal from '../../components/ui/Modal';
import Badge from '../../components/ui/Badge';
import Pagination from '../../components/ui/Pagination';
import Spinner from '../../components/ui/Spinner';

type Tab = 'pos' | 'history';

interface CartItem { medicineId: number; medicineName: string; unitPrice: number; quantity: number; }

const PAYMENT_METHODS = ['CASH', 'CARD', 'INSURANCE', 'MOBILE_MONEY'] as const;

export default function SalesPage() {
  const qc       = useQueryClient();
  const cashierId = useSelector((s: RootState) => s.auth.user?.id ?? 0);
  const [tab, setTab]             = useState<Tab>('pos');
  const [page, setPage]           = useState(0);
  const [cart, setCart]           = useState<CartItem[]>([]);
  const [medSearch, setMedSearch] = useState('');
  const [patientId, setPatientId] = useState('');
  const [discount, setDiscount]   = useState('0');
  const [payMethod, setPayMethod] = useState<typeof PAYMENT_METHODS[number]>('CASH');
  const [viewSale, setViewSale]   = useState<Sale | null>(null);

  // Medicine search results for POS
  const { data: medResults } = useQuery<PagedResponse<Medicine>>({
    queryKey: ['med-search-pos', medSearch],
    queryFn: () => medicineApi.get('', { params: { q: medSearch, size: 8 } }).then(r => r.data),
    enabled: medSearch.length >= 2,
  });

  // Sales history
  const { data: salesData, isLoading } = useQuery<PagedResponse<Sale>>({
    queryKey: ['sales', page],
    queryFn: () => salesApi.get('', { params: { page, size: 20 } }).then(r => r.data),
    enabled: tab === 'history',
  });

  const createSaleMut = useMutation({
    mutationFn: (body: object) => salesApi.post('', body).then(r => r.data),
    onSuccess: (sale: Sale) => {
      qc.invalidateQueries({ queryKey: ['sales'] });
      setCart([]); setPatientId(''); setDiscount('0'); setPayMethod('CASH');
      setViewSale(sale);
    },
  });

  const voidMut = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) =>
      salesApi.put(`/${id}/void`, { reason }).then(r => r.data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['sales'] }),
  });

  const refundMut = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) =>
      salesApi.put(`/${id}/refund`, { reason }).then(r => r.data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['sales'] }),
  });

  const addToCart = (med: Medicine) => {
    setCart(prev => {
      const existing = prev.find(i => i.medicineId === med.id);
      if (existing) return prev.map(i => i.medicineId === med.id ? { ...i, quantity: i.quantity + 1 } : i);
      return [...prev, { medicineId: med.id, medicineName: med.name, unitPrice: med.unitPrice, quantity: 1 }];
    });
    setMedSearch('');
  };

  const updateQty = (medicineId: number, qty: number) => {
    if (qty <= 0) setCart(prev => prev.filter(i => i.medicineId !== medicineId));
    else setCart(prev => prev.map(i => i.medicineId === medicineId ? { ...i, quantity: qty } : i));
  };

  const subtotal     = cart.reduce((s, i) => s + i.unitPrice * i.quantity, 0);
  const discountAmt  = subtotal * (parseFloat(discount) || 0) / 100;
  const total        = subtotal - discountAmt;

  const handleCheckout = () => {
    if (cart.length === 0) return;
    createSaleMut.mutate({
      cashierId,
      patientId:     patientId ? parseInt(patientId) : undefined,
      items:         cart.map(i => ({ medicineId: i.medicineId, quantity: i.quantity })),
      paymentMethod: payMethod,
      discountPercent: parseFloat(discount) || 0,
    });
  };

  const tabBtn = (t: Tab, label: string) => (
    <button onClick={() => setTab(t)}
      className={`px-5 py-2 text-sm font-medium border-b-2 transition-colors ${tab === t ? 'border-blue-600 text-blue-700' : 'border-transparent text-gray-500 hover:text-gray-700'}`}>
      {label}
    </button>
  );

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-800 mb-4">Sales</h1>

      <div className="flex gap-0 border-b mb-6">
        {tabBtn('pos', 'Point of Sale')}
        {tabBtn('history', 'History')}
      </div>

      {tab === 'pos' && (
        <div className="grid grid-cols-3 gap-6">
          {/* Left: medicine search */}
          <div className="col-span-2 space-y-4">
            <div className="relative">
              <input
                className="w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
                placeholder="Search medicine to add…"
                value={medSearch}
                onChange={e => setMedSearch(e.target.value)}
              />
              {medSearch.length >= 2 && medResults && medResults.content.length > 0 && (
                <div className="absolute z-10 mt-1 w-full bg-white border rounded-lg shadow-lg">
                  {medResults.content.map(m => (
                    <button key={m.id} type="button" onClick={() => addToCart(m)}
                      className="w-full text-left px-4 py-2.5 hover:bg-blue-50 text-sm border-b last:border-0">
                      <span className="font-medium">{m.name}</span>
                      <span className="text-gray-500 ml-2">{m.genericName}</span>
                      <span className="float-right text-blue-700 font-semibold">${m.unitPrice.toFixed(2)}</span>
                    </button>
                  ))}
                </div>
              )}
            </div>

            {/* Cart */}
            <div className="bg-white rounded-xl border overflow-hidden">
              {cart.length === 0 ? (
                <div className="text-center py-12 text-gray-400">Cart is empty. Search and add medicines above.</div>
              ) : (
                <table className="w-full text-sm">
                  <thead className="bg-gray-50 border-b">
                    <tr>
                      <th className="text-left px-4 py-3 font-medium text-gray-600">Medicine</th>
                      <th className="text-right px-4 py-3 font-medium text-gray-600">Price</th>
                      <th className="text-center px-4 py-3 font-medium text-gray-600">Qty</th>
                      <th className="text-right px-4 py-3 font-medium text-gray-600">Total</th>
                      <th className="px-4 py-3" />
                    </tr>
                  </thead>
                  <tbody>
                    {cart.map(item => (
                      <tr key={item.medicineId} className="border-b last:border-0">
                        <td className="px-4 py-3 font-medium text-gray-800">{item.medicineName}</td>
                        <td className="px-4 py-3 text-right text-gray-600">${item.unitPrice.toFixed(2)}</td>
                        <td className="px-4 py-3 text-center">
                          <div className="flex items-center justify-center gap-2">
                            <button onClick={() => updateQty(item.medicineId, item.quantity - 1)}
                              className="w-6 h-6 border rounded text-gray-600 hover:bg-gray-100 text-sm">−</button>
                            <span className="w-8 text-center">{item.quantity}</span>
                            <button onClick={() => updateQty(item.medicineId, item.quantity + 1)}
                              className="w-6 h-6 border rounded text-gray-600 hover:bg-gray-100 text-sm">+</button>
                          </div>
                        </td>
                        <td className="px-4 py-3 text-right font-medium">${(item.unitPrice * item.quantity).toFixed(2)}</td>
                        <td className="px-4 py-3 text-center">
                          <button onClick={() => setCart(c => c.filter(i => i.medicineId !== item.medicineId))}
                            className="text-red-400 hover:text-red-600 text-xs">✕</button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>

          {/* Right: payment panel */}
          <div className="space-y-4">
            <div className="bg-white rounded-xl border p-5 space-y-4">
              <h2 className="font-semibold text-gray-700">Payment</h2>

              <div>
                <label className="block text-xs text-gray-600 mb-1">Patient ID (optional)</label>
                <input type="number" className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                  value={patientId} onChange={e => setPatientId(e.target.value)} placeholder="Leave blank for walk-in" />
              </div>

              <div>
                <label className="block text-xs text-gray-600 mb-1">Payment Method</label>
                <select className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                  value={payMethod} onChange={e => setPayMethod(e.target.value as typeof payMethod)}>
                  {PAYMENT_METHODS.map(m => <option key={m} value={m}>{m.replace('_', ' ')}</option>)}
                </select>
              </div>

              <div>
                <label className="block text-xs text-gray-600 mb-1">Discount %</label>
                <input type="number" min="0" max="100" step="0.5"
                  className="w-full border rounded-lg px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                  value={discount} onChange={e => setDiscount(e.target.value)} />
              </div>

              <div className="border-t pt-3 space-y-1 text-sm">
                <div className="flex justify-between text-gray-600"><span>Subtotal</span><span>${subtotal.toFixed(2)}</span></div>
                <div className="flex justify-between text-gray-600"><span>Discount</span><span>−${discountAmt.toFixed(2)}</span></div>
                <div className="flex justify-between font-bold text-gray-800 text-base pt-1 border-t">
                  <span>Total</span><span>${total.toFixed(2)}</span>
                </div>
              </div>

              {createSaleMut.isError && <p className="text-red-500 text-xs">Sale failed. Check stock availability.</p>}

              <button onClick={handleCheckout} disabled={cart.length === 0 || createSaleMut.isPending}
                className="w-full bg-green-600 text-white py-3 rounded-lg font-semibold hover:bg-green-700 disabled:opacity-50">
                {createSaleMut.isPending ? 'Processing…' : `Charge $${total.toFixed(2)}`}
              </button>
            </div>
          </div>
        </div>
      )}

      {tab === 'history' && (
        isLoading ? <Spinner /> : (
          <>
            <div className="bg-white rounded-xl border overflow-hidden">
              <table className="w-full text-sm">
                <thead className="bg-gray-50 border-b">
                  <tr>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Invoice</th>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Patient</th>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Payment</th>
                    <th className="text-right px-4 py-3 font-medium text-gray-600">Total</th>
                    <th className="text-center px-4 py-3 font-medium text-gray-600">Status</th>
                    <th className="text-left px-4 py-3 font-medium text-gray-600">Date</th>
                    <th className="px-4 py-3" />
                  </tr>
                </thead>
                <tbody>
                  {salesData?.content.map(s => (
                    <tr key={s.id} className="border-b last:border-0 hover:bg-gray-50">
                      <td className="px-4 py-3 font-mono text-xs text-blue-700">{s.invoiceNumber}</td>
                      <td className="px-4 py-3 text-gray-600">{s.patientName ?? 'Walk-in'}</td>
                      <td className="px-4 py-3 text-gray-600">{s.paymentMethod.replace('_', ' ')}</td>
                      <td className="px-4 py-3 text-right font-semibold">${Number(s.totalAmount).toFixed(2)}</td>
                      <td className="px-4 py-3 text-center"><Badge label={s.status} /></td>
                      <td className="px-4 py-3 text-gray-500 text-xs">{new Date(s.createdAt).toLocaleString()}</td>
                      <td className="px-4 py-3 text-right">
                        <button onClick={() => setViewSale(s)} className="text-blue-600 hover:underline text-xs mr-3">View</button>
                        {s.status === 'COMPLETED' && (
                          <>
                            <button
                              onClick={() => { const r = prompt('Reason for void?'); if (r) voidMut.mutate({ id: s.id, reason: r }); }}
                              className="text-red-500 hover:underline text-xs">Void</button>
                            <span className="mx-1 text-gray-300">|</span>
                            <button
                              onClick={() => { const r = prompt('Reason for refund?'); if (r) refundMut.mutate({ id: s.id, reason: r }); }}
                              className="text-orange-500 hover:underline text-xs">Refund</button>
                          </>
                        )}
                      </td>
                    </tr>
                  ))}
                  {salesData?.content.length === 0 && (
                    <tr><td colSpan={7} className="text-center py-8 text-gray-400">No sales yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
            <Pagination page={page} totalPages={salesData?.totalPages ?? 0} onPageChange={setPage} />
          </>
        )
      )}

      {/* Invoice modal */}
      <Modal open={viewSale !== null} onClose={() => setViewSale(null)} title="Invoice" size="md">
        {viewSale && (
          <div className="space-y-4 text-sm">
            <div className="grid grid-cols-2 gap-2">
              {[['Invoice', viewSale.invoiceNumber], ['Date', new Date(viewSale.createdAt).toLocaleString()],
                ['Patient', viewSale.patientName ?? 'Walk-in'], ['Payment', viewSale.paymentMethod],
                ['Status', '']].map(([k, v]) => (
                <div key={k}><span className="text-gray-500">{k}: </span>
                  {k === 'Status' ? <Badge label={viewSale.status} /> : <span className="font-medium">{v}</span>}
                </div>
              ))}
            </div>
            <table className="w-full text-xs border rounded overflow-hidden">
              <thead className="bg-gray-50"><tr>
                <th className="text-left px-3 py-2">Medicine</th>
                <th className="text-right px-3 py-2">Qty</th>
                <th className="text-right px-3 py-2">Price</th>
                <th className="text-right px-3 py-2">Total</th>
              </tr></thead>
              <tbody>
                {viewSale.items.map((item, idx) => (
                  <tr key={idx} className="border-t">
                    <td className="px-3 py-2">{item.medicineName ?? `#${item.medicineId}`}</td>
                    <td className="px-3 py-2 text-right">{item.quantity}</td>
                    <td className="px-3 py-2 text-right">${Number(item.unitPrice).toFixed(2)}</td>
                    <td className="px-3 py-2 text-right">${Number(item.lineTotal).toFixed(2)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            <div className="text-right space-y-1">
              <div className="text-gray-600">Subtotal: ${Number(viewSale.subtotal).toFixed(2)}</div>
              <div className="text-gray-600">Discount ({viewSale.discountPercent}%): −${Number(viewSale.discountAmount).toFixed(2)}</div>
              <div className="font-bold text-base">Total: ${Number(viewSale.totalAmount).toFixed(2)}</div>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
