import { useQuery } from '@tanstack/react-query';
import { reportApi } from '../../api/axiosInstances';
import { LiveMetrics, InventoryReport, PrescriptionReport } from '../../types';
import Spinner from '../../components/ui/Spinner';

interface DashboardData {
  liveMetrics: LiveMetrics;
  inventory: InventoryReport;
  prescriptions: PrescriptionReport;
}

function MetricCard({ label, value, sub, color = 'blue' }: { label: string; value: string | number; sub?: string; color?: string }) {
  const colors: Record<string, string> = {
    blue:   'bg-blue-50 border-blue-200 text-blue-700',
    green:  'bg-green-50 border-green-200 text-green-700',
    red:    'bg-red-50 border-red-200 text-red-700',
    yellow: 'bg-yellow-50 border-yellow-200 text-yellow-700',
  };
  return (
    <div className={`rounded-xl border p-5 ${colors[color]}`}>
      <p className="text-sm font-medium opacity-80">{label}</p>
      <p className="text-3xl font-bold mt-1">{value}</p>
      {sub && <p className="text-xs mt-1 opacity-70">{sub}</p>}
    </div>
  );
}

export default function DashboardPage() {
  const { data, isLoading, isError } = useQuery<DashboardData>({
    queryKey: ['dashboard'],
    queryFn: () => reportApi.get('/dashboard').then(r => r.data),
    refetchInterval: 30_000,
  });

  if (isLoading) return <Spinner />;

  const metrics       = data?.liveMetrics;
  const inventory     = data?.inventory;
  const prescriptions = data?.prescriptions;

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-800 mb-6">Dashboard</h1>

      {isError && (
        <div className="mb-4 p-3 bg-yellow-50 border border-yellow-200 rounded-lg text-yellow-700 text-sm">
          Live data unavailable — report-service may be offline.
        </div>
      )}

      <h2 className="text-xs font-semibold text-gray-400 uppercase tracking-widest mb-3">Today</h2>
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
        <MetricCard label="Sales Today"     value={metrics?.salesToday ?? '—'}  color="blue" />
        <MetricCard label="Revenue Today"   value={metrics ? `$${Number(metrics.revenueToday).toFixed(2)}` : '—'} color="green" />
        <MetricCard label="Items Sold"      value={metrics?.totalItemsSoldToday ?? '—'} color="blue" />
        <MetricCard label="Low Stock Items" value={inventory?.lowStockCount ?? '—'} color="red"
          sub={inventory ? `${inventory.expiringWithin7DaysCount} expiring in 7 days` : undefined} />
      </div>

      <h2 className="text-xs font-semibold text-gray-400 uppercase tracking-widest mb-3">Inventory</h2>
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
        <MetricCard label="Total Batches"      value={inventory?.totalBatches ?? '—'}              color="blue" />
        <MetricCard label="Low Stock"          value={inventory?.lowStockCount ?? '—'}              color="red" />
        <MetricCard label="Expiring (30 days)" value={inventory?.expiringWithin30DaysCount ?? '—'} color="yellow" />
        <MetricCard label="Expiring (7 days)"  value={inventory?.expiringWithin7DaysCount ?? '—'}  color="red" />
      </div>

      <h2 className="text-xs font-semibold text-gray-400 uppercase tracking-widest mb-3">Prescriptions</h2>
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
        <MetricCard label="Total"          value={prescriptions?.totalPrescriptions ?? '—'} color="blue" />
        <MetricCard label="Pending"        value={prescriptions?.pending ?? '—'}             color="yellow" />
        <MetricCard label="Dispensed"      value={prescriptions?.fullyDispensed ?? '—'}     color="green" />
        <MetricCard label="Dispensing Rate" value={prescriptions ? `${prescriptions.dispensingRatePercent}%` : '—'} color="green" />
      </div>

      {inventory && inventory.lowStockItems.length > 0 && (
        <div>
          <h2 className="text-xs font-semibold text-gray-400 uppercase tracking-widest mb-3">Low Stock Alerts</h2>
          <div className="bg-white rounded-xl border overflow-hidden">
            <table className="w-full text-sm">
              <thead className="bg-gray-50 border-b">
                <tr>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Medicine</th>
                  <th className="text-left px-4 py-3 font-medium text-gray-600">Batch</th>
                  <th className="text-right px-4 py-3 font-medium text-gray-600">In Stock</th>
                  <th className="text-right px-4 py-3 font-medium text-gray-600">Reorder At</th>
                </tr>
              </thead>
              <tbody>
                {inventory.lowStockItems.slice(0, 5).map(item => (
                  <tr key={item.id} className="border-b last:border-0 hover:bg-gray-50">
                    <td className="px-4 py-3 font-medium text-gray-800">{item.medicineName ?? `#${item.medicineId}`}</td>
                    <td className="px-4 py-3 text-gray-600">{item.batchNumber}</td>
                    <td className="px-4 py-3 text-right text-red-600 font-semibold">{item.quantityInStock}</td>
                    <td className="px-4 py-3 text-right text-gray-500">{item.reorderLevel}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
