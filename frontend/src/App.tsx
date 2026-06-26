import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { Provider } from 'react-redux';
import { store } from './store';

const queryClient = new QueryClient({
  defaultOptions: { queries: { staleTime: 30_000, retry: 1 } },
});

// Lazy-loaded pages (to be implemented)
import LoginPage from './features/auth/LoginPage';
import DashboardPage from './features/dashboard/DashboardPage';
import MedicinesPage from './features/medicines/MedicinesPage';
import InventoryPage from './features/inventory/InventoryPage';
import PrescriptionsPage from './features/prescriptions/PrescriptionsPage';
import PatientsPage from './features/patients/PatientsPage';
import SalesPage from './features/sales/SalesPage';
import SuppliersPage from './features/suppliers/SuppliersPage';
import ReportsPage from './features/reports/ReportsPage';
import PrivateRoute from './components/PrivateRoute';
import RoleRoute from './components/RoleRoute';
import Layout from './components/Layout';

export default function App() {
  return (
    <Provider store={store}>
      <QueryClientProvider client={queryClient}>
        <BrowserRouter>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route element={<PrivateRoute />}>
              <Route element={<Layout />}>
                <Route path="/" element={<Navigate to="/dashboard" replace />} />

                {/* All roles */}
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route path="/medicines" element={<MedicinesPage />} />

                {/* ADMIN, PHARMACIST, SUPPLIER_MANAGER */}
                <Route element={<RoleRoute allowedRoles={['ADMIN', 'PHARMACIST', 'SUPPLIER_MANAGER']} />}>
                  <Route path="/inventory" element={<InventoryPage />} />
                </Route>

                {/* ADMIN, PHARMACIST, CASHIER, DOCTOR */}
                <Route element={<RoleRoute allowedRoles={['ADMIN', 'PHARMACIST', 'CASHIER', 'DOCTOR']} />}>
                  <Route path="/prescriptions" element={<PrescriptionsPage />} />
                  <Route path="/patients"      element={<PatientsPage />} />
                </Route>

                {/* ADMIN, PHARMACIST, CASHIER */}
                <Route element={<RoleRoute allowedRoles={['ADMIN', 'PHARMACIST', 'CASHIER']} />}>
                  <Route path="/sales" element={<SalesPage />} />
                </Route>

                {/* ADMIN, SUPPLIER_MANAGER */}
                <Route element={<RoleRoute allowedRoles={['ADMIN', 'SUPPLIER_MANAGER']} />}>
                  <Route path="/suppliers" element={<SuppliersPage />} />
                </Route>

                {/* ADMIN, PHARMACIST, SUPPLIER_MANAGER */}
                <Route element={<RoleRoute allowedRoles={['ADMIN', 'PHARMACIST', 'SUPPLIER_MANAGER']} />}>
                  <Route path="/reports" element={<ReportsPage />} />
                </Route>
              </Route>
            </Route>
          </Routes>
        </BrowserRouter>
      </QueryClientProvider>
    </Provider>
  );
}
