import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { reportApi } from '../../api/axiosInstances';
import { SalesReport, InventoryReport, PrescriptionReport, LiveMetrics } from '../../types';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';

type Tab = 'live' | 'sales' | 'inventory' | 'prescriptions';

function StatRow({ label, value, highlight }: { label: string; value: string | number; highlight?: boolean }) {
  return (
    <div className={`flex justify-between py-2.5 border-b last:border-0 ${highlight ? 'font-semibold text-gray-800' : 'text-gray-600'}`}>
      <span>{label}</span>
      <span className={highlight ? 'text-blue-700' : ''}>{value}</span>
    </div>
  );
}

export default function ReportsPage() {
  const [tab, setTab] = useState<Tab>('live');
  const today = new Date().toISOString().slice(0, 10);
  const firstOfMonth = new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().slice(0, 10);
  const [fromDate, setFromDate] = useState(firstOfMonth);
  const [toDate, setToDate]     = useState(today);
  const [expiryDays, setExpiryDays] = useState(30);

  const liveQuery = useQuery<{ liveMetrics: LiveMetrics }>({
    queryKey: ['report-live'],
    queryFn: () => reportApi.get('/dashboard').then(r => r.data),
    refetchInterval: 30_000,
    enabled: tab === 'live',
  });

  const salesQuery = useQuery<SalesReport>({
    queryKey: ['report-sales', fromDate, toDate],
    queryFn: () => reportApi.get('/sales', { params: { from: fromDate, to: toDate } }).then(r => r.data),
    enabled: tab === 'sales',
  });

  const inventoryQuery = useQuery<InventoryReport>({
    queryKey: ['report-inventory', expiryDays],
    queryFn: () => reportApi.get('/inventory', { params: { expiryDays } }).then(r => r.data),
    enabled: tab === 'inventory',
  });

  const prescriptionQuery = useQuery<PrescriptionReport>({
    queryKey: ['report-prescriptions'],
    queryFn: () => reportApi.get('/prescriptions').then(r => r.data),
    enabled: tab === 'prescriptions',
  });

  const tabBtn = (t: Tab, label: string) => (
    <button onClick={() => setTab(t)}
      className={`px-5 py-2 text-sm font-medium border-b-2 transition-colors ${tab === t ? 'border-blue-600 text-blue-700' : 'border-transparent text-gray-500 hover:text-gray-700'}`}>
      {label}
    </button>
  );

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-800 mb-4">Reports</h1>

      <div className="flex gap-0 border-b mb-6">
        {tabBtn('live', 'Live Metrics')}
        {tabBtn('sales', 'Sales Report')}
        {tabBtn('inventory', 'Inventory Report')}
        {tabBtn('prescriptions', 'Prescriptions')}
      </div>

      {/* Live Metrics */}
      {tab === 'live' && (
        liveQuery.isLoading ? <Spinner /> : (
          <div className="max-w-md">
            <div className="flex items-center justify-between mb-4">
              <h2 className="font-semibold text-gray-700">Today's Live Metrics</h2>
              <span className="text-xs text-gray-400">
                Updated: {liveQuery.data?.liveMetrics.lastUpdated ? new Date(liveQuery.data.liveMetrics.lastUpdated).toLocaleTimeString() : '—'}
              </span>
            </div>
            <div className="bg-white rounded-xl border p-4 text-sm">
              <StatRow label="Date"            value={liveQuery.data?.liveMetrics.date ?? '—'} />
              <StatRow label="Sales Today"     value={liveQuery.data?.liveMetrics.salesToday ?? 0} highlight />
              <StatRow label="Revenue Today"   value={`$${Number(liveQuery.data?.liveMetrics.revenueToday ?? 0).toFixed(2)}`} highlight />
              <StatRow label="Items Sold"      value={liveQuery.data?.liveMetrics.totalItemsSoldToday ?? 0} />
            </div>
            <p className="text-xs text-gray-400 mt-3">Auto-refreshes every 30 seconds from Kafka stream.</p>
          </div>
        )
      )}

      {/* Sales Report */}
      {tab === 'sales' && (
        <div>
          <div className="flex gap-3 items-end mb-6">
            <div>
              <label className="block text-xs text-gray-600 mb-1">From</label>
              <input type="date" className="border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
                value={fromDate} onChange={e => setFromDate(e.target.value)} />
            </div>
            <div>
              <label className="block text-xs text-gray-600 mb-1">To</label>
              <input type="date" className="border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
                value={toDate} onChange={e => setToDate(e.target.value)} />
            </div>
          </div>

          {salesQuery.isLoading ? <Spinner /> : salesQuery.data ? (
            <div className="space-y-6">
              {/* Summary */}
              <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
                {[
                  { label: 'Transactions', value: salesQuery.data.totalTransactions },
                  { label: 'Total Revenue', value: `$${Number(salesQuery.data.totalRevenue).toFixed(2)}` },
                  { label: 'Total Discount', value: `$${Number(salesQuery.data.totalDiscountGiven).toFixed(2)}` },
                  { label: 'Avg Transaction', value: `$${Number(salesQuery.data.averageTransactionValue).toFixed(2)}` },
                ].map(card => (
                  <div key={card.label} className="bg-white rounded-xl border p-4">
                    <p className="text-xs text-gray-500">{card.label}</p>
                    <p className="text-2xl font-bold text-blue-700 mt-1">{card.value}</p>
                  </div>
                ))}
              </div>

              {/* By payment method */}
              <div className="bg-white rounded-xl border p-4">
                <h3 className="font-semibold text-gray-700 mb-3">By Payment Method</h3>
                <div className="text-sm">
                  {Object.entries(salesQuery.data.transactionsByPaymentMethod).map(([method, count]) => (
                    <div key={method} className="flex justify-between py-2 border-b last:border-0">
                      <span className="text-gray-600">{method.replace('_', ' ')}</span>
                      <span className="font-medium">{count} tx — ${Number(salesQuery.data.revenueByPaymentMethod[method] ?? 0).toFixed(2)}</span>
                    </div>
                  ))}
                  {Object.keys(salesQuery.data.transactionsByPaymentMethod).length === 0 && (
                    <p className="text-gray-400 text-center py-4">No data for this period.</p>
                  )}
                </div>
              </div>

              {/* Daily breakdown */}
              {salesQuery.data.dailyBreakdown.length > 0 && (
                <div className="bg-white rounded-xl border overflow-hidden">
                  <div className="px-4 py-3 border-b font-semibold text-gray-700 text-sm">Daily Breakdown</div>
                  <table className="w-full text-sm">
                    <thead className="bg-gray-50 border-b">
                      <tr>
                        <th className="text-left px-4 py-2 font-medium text-gray-600">Date</th>
                        <th className="text-right px-4 py-2 font-medium text-gray-600">Transactions</th>
                        <th className="text-right px-4 py-2 font-medium text-gray-600">Revenue</th>
                        <th className="text-right px-4 py-2 font-medium text-gray-600">Discount</th>
                      </tr>
                    </thead>
                    <tbody>
                      {salesQuery.data.dailyBreakdown.map(day => (
                        <tr key={day.date} className="border-b last:border-0 hover:bg-gray-50">
                          <td className="px-4 py-2 text-gray-700">{day.date}</td>
                          <td className="px-4 py-2 text-right">{day.transactions}</td>
                          <td className="px-4 py-2 text-right font-medium">${Number(day.revenue).toFixed(2)}</td>
                          <td className="px-4 py-2 text-right text-gray-500">${Number(day.discountGiven).toFixed(2)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          ) : null}
        </div>
      )}

      {/* Inventory Report */}
      {tab === 'inventory' && (
        <div>
          <div className="flex items-end gap-3 mb-6">
            <div>
              <label className="block text-xs text-gray-600 mb-1">Expiry window (days)</label>
              <select className="border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
                value={expiryDays} onChange={e => setExpiryDays(parseInt(e.target.value))}>
                <option value={7}>7 days</option>
                <option value={30}>30 days</option>
                <option value={60}>60 days</option>
                <option value={90}>90 days</option>
              </select>
            </div>
          </div>

          {inventoryQuery.isLoading ? <Spinner /> : inventoryQuery.data ? (
            <div className="space-y-6">
              <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
                {[
                  { label: 'Total Batches',         value: inventoryQuery.data.totalBatches,              color: 'text-blue-700' },
                  { label: 'Low Stock',              value: inventoryQuery.data.lowStockCount,             color: 'text-red-600' },
                  { label: `Expiring (${expiryDays}d)`, value: inventoryQuery.data.expiringWithin30DaysCount, color: 'text-yellow-600' },
                  { label: 'Expiring (7 days)',      value: inventoryQuery.data.expiringWithin7DaysCount,  color: 'text-red-600' },
                ].map(c => (
                  <div key={c.label} className="bg-white rounded-xl border p-4">
                    <p className="text-xs text-gray-500">{c.label}</p>
                    <p className={`text-2xl font-bold mt-1 ${c.color}`}>{c.value}</p>
                  </div>
                ))}
              </div>

              {inventoryQuery.data.lowStockItems.length > 0 && (
                <div className="bg-white rounded-xl border overflow-hidden">
                  <div className="px-4 py-3 border-b font-semibold text-gray-700 text-sm text-red-600">Low Stock Items</div>
                  <table className="w-full text-sm">
                    <thead className="bg-gray-50 border-b"><tr>
                      <th className="text-left px-4 py-2 font-medium text-gray-600">Medicine</th>
                      <th className="text-left px-4 py-2 font-medium text-gray-600">Batch</th>
                      <th className="text-right px-4 py-2 font-medium text-gray-600">In Stock</th>
                      <th className="text-right px-4 py-2 font-medium text-gray-600">Reorder At</th>
                    </tr></thead>
                    <tbody>
                      {inventoryQuery.data.lowStockItems.map(item => (
                        <tr key={item.id} className="border-b last:border-0 hover:bg-gray-50">
                          <td className="px-4 py-2 font-medium">{item.medicineName ?? `#${item.medicineId}`}</td>
                          <td className="px-4 py-2 text-gray-600 font-mono text-xs">{item.batchNumber}</td>
                          <td className="px-4 py-2 text-right text-red-600 font-bold">{item.quantityInStock}</td>
                          <td className="px-4 py-2 text-right text-gray-500">{item.reorderLevel}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              {inventoryQuery.data.expiringItems.length > 0 && (
                <div className="bg-white rounded-xl border overflow-hidden">
                  <div className="px-4 py-3 border-b font-semibold text-yellow-700 text-sm">Expiring Items</div>
                  <table className="w-full text-sm">
                    <thead className="bg-gray-50 border-b"><tr>
                      <th className="text-left px-4 py-2 font-medium text-gray-600">Medicine</th>
                      <th className="text-left px-4 py-2 font-medium text-gray-600">Batch</th>
                      <th className="text-right px-4 py-2 font-medium text-gray-600">Qty</th>
                      <th className="text-left px-4 py-2 font-medium text-gray-600">Expiry</th>
                      <th className="text-right px-4 py-2 font-medium text-gray-600">Days Left</th>
                    </tr></thead>
                    <tbody>
                      {inventoryQuery.data.expiringItems.map(item => (
                        <tr key={item.id} className={`border-b last:border-0 hover:bg-gray-50 ${(item.daysUntilExpiry ?? 999) <= 7 ? 'bg-red-50' : ''}`}>
                          <td className="px-4 py-2 font-medium">{item.medicineName ?? `#${item.medicineId}`}</td>
                          <td className="px-4 py-2 text-gray-600 font-mono text-xs">{item.batchNumber}</td>
                          <td className="px-4 py-2 text-right">{item.quantityInStock}</td>
                          <td className="px-4 py-2 text-gray-600">{item.expiryDate}</td>
                          <td className={`px-4 py-2 text-right font-bold ${(item.daysUntilExpiry ?? 999) <= 7 ? 'text-red-600' : 'text-yellow-600'}`}>
                            {item.daysUntilExpiry ?? '—'}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          ) : null}
        </div>
      )}

      {/* Prescription Report */}
      {tab === 'prescriptions' && (
        prescriptionQuery.isLoading ? <Spinner /> : prescriptionQuery.data ? (
          <div className="space-y-6 max-w-lg">
            <div className="bg-white rounded-xl border p-5 text-sm">
              <h3 className="font-semibold text-gray-700 mb-4">Prescription Summary</h3>
              <StatRow label="Total Prescriptions"  value={prescriptionQuery.data.totalPrescriptions} highlight />
              <StatRow label="Pending"              value={prescriptionQuery.data.pending} />
              <StatRow label="Partially Dispensed" value={prescriptionQuery.data.partiallyDispensed} />
              <StatRow label="Fully Dispensed"     value={prescriptionQuery.data.fullyDispensed} />
              <StatRow label="Cancelled"           value={prescriptionQuery.data.cancelled} />
              <StatRow label="Expired"             value={prescriptionQuery.data.expired} />
            </div>

            <div className="bg-white rounded-xl border p-5">
              <h3 className="font-semibold text-gray-700 mb-3">Dispensing Rate</h3>
              <div className="text-4xl font-bold text-blue-700 mb-2">
                {prescriptionQuery.data.dispensingRatePercent}%
              </div>
              <div className="w-full bg-gray-100 rounded-full h-3">
                <div className="bg-blue-600 h-3 rounded-full transition-all"
                  style={{ width: `${Math.min(100, prescriptionQuery.data.dispensingRatePercent)}%` }} />
              </div>
              <p className="text-xs text-gray-400 mt-2">
                Fully dispensed / (total − cancelled)
              </p>
            </div>

            <div className="bg-white rounded-xl border p-5">
              <h3 className="font-semibold text-gray-700 mb-3">Status Breakdown</h3>
              {Object.entries(prescriptionQuery.data.countByStatus).map(([status, count]) => (
                <div key={status} className="flex items-center justify-between py-2 border-b last:border-0">
                  <Badge label={status} />
                  <span className="font-semibold">{count}</span>
                </div>
              ))}
            </div>
          </div>
        ) : null
      )}
    </div>
  );
}
