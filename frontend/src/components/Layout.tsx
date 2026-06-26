import { Outlet, NavLink, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { logout } from '../store/authSlice';
import { RootState } from '../store';
import { User } from '../types';

type Role = User['role'];

const navItems: { to: string; label: string; roles: Role[] }[] = [
  { to: '/dashboard',     label: 'Dashboard',     roles: ['ADMIN', 'PHARMACIST', 'CASHIER', 'SUPPLIER_MANAGER', 'DOCTOR'] },
  { to: '/medicines',     label: 'Medicines',     roles: ['ADMIN', 'PHARMACIST', 'CASHIER', 'SUPPLIER_MANAGER', 'DOCTOR'] },
  { to: '/inventory',     label: 'Inventory',     roles: ['ADMIN', 'PHARMACIST', 'SUPPLIER_MANAGER'] },
  { to: '/prescriptions', label: 'Prescriptions', roles: ['ADMIN', 'PHARMACIST', 'CASHIER', 'DOCTOR'] },
  { to: '/patients',      label: 'Patients',      roles: ['ADMIN', 'PHARMACIST', 'CASHIER', 'DOCTOR'] },
  { to: '/sales',         label: 'Sales',         roles: ['ADMIN', 'PHARMACIST', 'CASHIER'] },
  { to: '/suppliers',     label: 'Suppliers',     roles: ['ADMIN', 'SUPPLIER_MANAGER'] },
  { to: '/reports',       label: 'Reports',       roles: ['ADMIN', 'PHARMACIST', 'SUPPLIER_MANAGER'] },
];

export default function Layout() {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const user = useSelector((s: RootState) => s.auth.user);

  const handleLogout = () => {
    dispatch(logout());
    navigate('/login');
  };

  const visibleNavItems = navItems.filter(
    (item) => user && item.roles.includes(user.role)
  );

  return (
    <div className="flex h-screen bg-gray-50">
      <aside className="w-56 bg-blue-800 text-white flex flex-col">
        <div className="p-4 text-lg font-bold border-b border-blue-700">
          PharmaCare
        </div>
        <nav className="flex-1 py-4">
          {visibleNavItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `block px-4 py-2 text-sm hover:bg-blue-700 ${isActive ? 'bg-blue-700 font-semibold' : ''}`
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>
        <div className="p-4 border-t border-blue-700 text-sm">
          <p className="font-medium">{user?.firstName} {user?.lastName}</p>
          <p className="text-blue-300 text-xs mb-2">{user?.role}</p>
          <button onClick={handleLogout} className="text-blue-200 hover:text-white text-xs">
            Logout
          </button>
        </div>
      </aside>
      <main className="flex-1 overflow-auto p-6">
        <Outlet />
      </main>
    </div>
  );
}
