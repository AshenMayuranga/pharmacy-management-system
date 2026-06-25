interface Props { label: string; color?: string; }

const presets: Record<string, string> = {
  // Prescription / PO status
  PENDING:             'bg-yellow-100 text-yellow-800',
  PARTIALLY_DISPENSED: 'bg-blue-100 text-blue-800',
  DISPENSED:           'bg-green-100 text-green-800',
  EXPIRED:             'bg-red-100 text-red-800',
  CANCELLED:           'bg-gray-100 text-gray-600',
  // Sale status
  COMPLETED:           'bg-green-100 text-green-800',
  REFUNDED:            'bg-purple-100 text-purple-800',
  VOIDED:              'bg-gray-100 text-gray-600',
  // PO status
  APPROVED:            'bg-blue-100 text-blue-800',
  RECEIVED:            'bg-green-100 text-green-800',
  // Boolean-like
  active:              'bg-green-100 text-green-700',
  inactive:            'bg-red-100 text-red-700',
  'LOW STOCK':         'bg-red-100 text-red-700',
  'IN STOCK':          'bg-green-100 text-green-700',
};

export default function Badge({ label, color }: Props) {
  const cls = color ?? presets[label] ?? 'bg-gray-100 text-gray-700';
  return <span className={`inline-block px-2 py-0.5 rounded-full text-xs font-medium ${cls}`}>{label}</span>;
}
