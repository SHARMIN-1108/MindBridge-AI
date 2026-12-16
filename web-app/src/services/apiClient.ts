import axios, { AxiosError, AxiosRequestConfig } from 'axios';
import { authStorage } from '../utilities/storage';

export const API_BASE_URL =
  (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/+$/, '') ||
  'http://localhost/MindBridge_backend';

export class ApiError extends Error {
  status: number;
  isNetworkError: boolean;
  isUnauthorized: boolean;
  details?: unknown;

  constructor(
    message: string,
    options?: { status?: number; isNetworkError?: boolean; isUnauthorized?: boolean; details?: unknown },
  ) {
    super(message);
    this.name = 'ApiError';
    this.status = options?.status ?? 0;
    this.isNetworkError = Boolean(options?.isNetworkError);
    this.isUnauthorized = Boolean(options?.isUnauthorized);
    this.details = options?.details;
  }
}

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: {
    Accept: 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = authStorage.getToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<{ message?: string }>) => {
    const status = error.response?.status ?? 0;
    const isNetworkError = !error.response;
    const isUnauthorized = status === 401;

    if (isUnauthorized) {
      authStorage.clear();
      window.dispatchEvent(new CustomEvent('mindbridge:unauthorized'));
    }

    const message =
      error.response?.data?.message ||
      (isNetworkError
        ? 'Unable to reach MindBridge server. Check that Apache is running.'
        : error.message || `Request failed (${status})`);

    return Promise.reject(
      new ApiError(message, {
        status,
        isNetworkError,
        isUnauthorized,
        details: error.response?.data,
      }),
    );
  },
);

export async function apiGet<T>(url: string, params?: Record<string, unknown>, config?: AxiosRequestConfig): Promise<T> {
  const { data } = await apiClient.get<T>(url, { params, ...config });
  return data;
}

export async function apiPostJson<T>(url: string, body?: unknown, config?: AxiosRequestConfig): Promise<T> {
  const { data } = await apiClient.post<T>(url, body, {
    headers: { 'Content-Type': 'application/json' },
    ...config,
  });
  return data;
}

export async function apiPostForm<T>(
  url: string,
  fields: Record<string, string | number | boolean | null | undefined>,
  config?: AxiosRequestConfig,
): Promise<T> {
  const params = new URLSearchParams();
  Object.entries(fields).forEach(([key, value]) => {
    if (value !== undefined && value !== null) {
      params.append(key, String(value));
    }
  });
  const { data } = await apiClient.post<T>(url, params, {
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    ...config,
  });
  return data;
}

export async function apiPostMultipart<T>(
  url: string,
  formData: FormData,
  config?: AxiosRequestConfig,
): Promise<T> {
  const { data } = await apiClient.post<T>(url, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    ...config,
  });
  return data;
}
