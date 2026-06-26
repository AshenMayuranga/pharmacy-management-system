import { Navigate, Outlet } from 'react-router-dom';
import { useSelector } from 'react-redux';
import { RootState } from '../store';
import { User } from '../types';

interface Props {
  allowedRoles: User['role'][];
}

export default function RoleRoute({ allowedRoles }: Props) {
  const user = useSelector((s: RootState) => s.auth.user);
  if (!user) return <Navigate to="/login" replace />;
  return allowedRoles.includes(user.role)
    ? <Outlet />
    : <Navigate to="/dashboard" replace />;
}
