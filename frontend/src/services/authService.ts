import { apiClient } from './api';
import type {
  LoginRequest,
  RegisterRequest,
  SessionResponse,
  UserResponse,
} from '../types/auth';

export async function registerAccount(payload: RegisterRequest): Promise<UserResponse> {
  const { data } = await apiClient.post<UserResponse>('/api/v1/auth/register', payload);
  return data;
}

export async function loginAccount(payload: LoginRequest): Promise<SessionResponse> {
  const { data } = await apiClient.post<SessionResponse>('/api/v1/auth/login', payload);
  return data;
}

export async function logoutAccount(): Promise<void> {
  await apiClient.post('/api/v1/auth/logout');
}
