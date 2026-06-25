import axios from 'axios';

const GATEWAY = import.meta.env.VITE_API_GATEWAY_URL ?? 'http://localhost:8080';

function createClient(basePath: string) {
  const instance = axios.create({ baseURL: `${GATEWAY}${basePath}` });

  instance.interceptors.request.use((config) => {
    const token = localStorage.getItem('accessToken');
    if (token) config.headers.Authorization = `Bearer ${token}`;
    return config;
  });

  instance.interceptors.response.use(
    (res) => res,
    (err) => {
      if (err.response?.status === 401) {
        localStorage.removeItem('accessToken');
        window.location.href = '/login';
      }
      return Promise.reject(err);
    }
  );

  return instance;
}

export const authApi        = createClient('/api/auth');
export const medicineApi    = createClient('/api/medicines');
export const inventoryApi   = createClient('/api/inventory');
export const prescriptionApi = createClient('/api/prescriptions');
export const patientApi     = createClient('/api/patients');
export const salesApi       = createClient('/api/sales');
export const supplierApi    = createClient('/api/suppliers');
export const reportApi      = createClient('/api/reports');
