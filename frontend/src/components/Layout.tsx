import { Outlet, NavLink, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { logout } from '../store/authSlice';
import { RootState } from '../store';

const navItems = [
  { to: '/dashboard',     label: 'Dashboard' },
  { to: '/medicines',     label: 'Medicines' },
  { to: '/inventory',     label: 'Inventory' },
  { to: '/prescriptions', label: 'Prescriptions' },
  { to: '/patients',      label: 'Patients' },
  { to: '/sales',         label: 'Sales' },
  { to: '/suppliers',     label: 'Suppliers' },
  { to: '/reports',       label: 'Reports' },
];

export default function Layout() {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const user = useSelector((s: RootState) => s.auth.user);

  const handleLogout = () => {
    dispatch(logout());
    navigate('/login');
  };

  return (
    <div className="flex h-screen bg-gray-50">
      <aside className="w-56 bg-blue-800 text-white flex flex-col">
        <div className="p-4 text-lg font-bold border-b border-blue-700">
          PharmaCare
        </div>
        <nav className="flex-1 py-4">
          {navItems.map((item) => (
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
