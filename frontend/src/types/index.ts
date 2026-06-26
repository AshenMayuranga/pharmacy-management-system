// Auth
export interface User {
  id: number;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  role: 'ADMIN' | 'PHARMACIST' | 'CASHIER' | 'SUPPLIER_MANAGER' | 'DOCTOR';
}

// Medicine
export interface Medicine {
  id: number;
  name: string;
  genericName: string;
  brand?: string;
  category: string;
  dosageForm: string;
  strength?: string;
  description?: string;
  manufacturer?: string;
  unitPrice: number;
  requiresPrescription: boolean;
  active: boolean;
  createdAt?: string;
}

// Inventory
export interface InventoryItem {
  id: number;
  medicineId: number;
  medicineName?: string;
  batchNumber: string;
  quantityInStock: number;
  reorderLevel: number;
  expiryDate: string;
  manufactureDate?: string;
  supplierId?: number;
  lastUpdated: string;
  lowStock?: boolean;
  daysUntilExpiry?: number;
}

export interface InventoryTransaction {
  id: number;
  inventoryItemId: number;
  medicineId: number;
  type: 'STOCK_IN' | 'STOCK_OUT' | 'ADJUSTMENT';
  quantity: number;
  reason?: string;
  createdAt: string;
}

// Patient
export interface Patient {
  id: number;
  firstName: string;
  lastName: string;
  fullName?: string;
  dateOfBirth: string;
  age?: number;
  gender?: 'MALE' | 'FEMALE' | 'OTHER';
  phone?: string;
  email?: string;
  address?: string;
  allergies?: string;
  medicalHistory?: string;
  createdAt?: string;
}

// Prescription
export interface PrescriptionItem {
  id: number;
  medicineId: number;
  medicineName?: string;
  genericName?: string;
  dosageForm?: string;
  strength?: string;
  quantityPrescribed: number;
  quantityDispensed: number;
  quantityRemaining?: number;
  dosageInstructions?: string;
  durationDays?: number;
  fullyDispensed?: boolean;
}

export interface Prescription {
  id: number;
  patientId: number;
  patientName?: string;
  patientPhone?: string;
  patientAllergies?: string;
  doctorName: string;
  doctorLicense?: string;
  issueDate: string;
  expiryDate?: string;
  status: 'PENDING' | 'PARTIALLY_DISPENSED' | 'DISPENSED' | 'EXPIRED' | 'CANCELLED';
  items: PrescriptionItem[];
  notes?: string;
  expired?: boolean;
  createdAt?: string;
}

// Sales
export interface SaleItem {
  id?: number;
  medicineId: number;
  medicineName?: string;
  genericName?: string;
  dosageForm?: string;
  strength?: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

export interface Sale {
  id: number;
  invoiceNumber: string;
  patientId?: number;
  patientName?: string;
  prescriptionId?: number;
  cashierId: number;
  subtotal: number;
  discountPercent: number;
  discountAmount: number;
  totalAmount: number;
  paymentMethod: 'CASH' | 'CARD' | 'INSURANCE' | 'MOBILE_MONEY';
  status: 'COMPLETED' | 'REFUNDED' | 'VOIDED';
  notes?: string;
  items: SaleItem[];
  createdAt: string;
}

// Supplier
export interface Supplier {
  id: number;
  name: string;
  contactPerson?: string;
  email?: string;
  phone: string;
  address?: string;
  licenseNumber?: string;
  active: boolean;
  createdAt?: string;
}

export interface PurchaseOrderItem {
  id: number;
  medicineId: number;
  medicineName?: string;
  genericName?: string;
  quantityOrdered: number;
  quantityReceived?: number;
  unitCost: number;
  lineTotal: number;
}

export interface PurchaseOrder {
  id: number;
  orderNumber: string;
  supplierId: number;
  supplierName?: string;
  status: 'PENDING' | 'APPROVED' | 'RECEIVED' | 'CANCELLED';
  totalAmount: number;
  expectedDeliveryDate?: string;
  receivedDate?: string;
  notes?: string;
  items: PurchaseOrderItem[];
  createdAt?: string;
}

// Reports
export interface LiveMetrics {
  date: string;
  salesToday: number;
  revenueToday: number;
  totalItemsSoldToday: number;
  lastUpdated: string;
}

export interface DailySalesEntry {
  date: string;
  transactions: number;
  revenue: number;
  discountGiven: number;
}

export interface SalesReport {
  fromDate: string;
  toDate: string;
  totalTransactions: number;
  totalRevenue: number;
  totalDiscountGiven: number;
  averageTransactionValue: number;
  transactionsByPaymentMethod: Record<string, number>;
  revenueByPaymentMethod: Record<string, number>;
  dailyBreakdown: DailySalesEntry[];
}

export interface InventoryReportItem {
  id: number;
  medicineId: number;
  medicineName?: string;
  batchNumber: string;
  quantityInStock: number;
  reorderLevel: number;
  expiryDate: string;
  daysUntilExpiry?: number;
  lowStock?: boolean;
}

export interface InventoryReport {
  totalBatches: number;
  lowStockCount: number;
  expiringWithin30DaysCount: number;
  expiringWithin7DaysCount: number;
  lowStockItems: InventoryReportItem[];
  expiringItems: InventoryReportItem[];
}

export interface PrescriptionReport {
  totalPrescriptions: number;
  pending: number;
  partiallyDispensed: number;
  fullyDispensed: number;
  cancelled: number;
  expired: number;
  dispensingRatePercent: number;
  countByStatus: Record<string, number>;
}

// Common
export interface PagedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}
