import { apiClient } from './api';
import type { UserResponse, UserUpdate } from '../types/auth';

export async function fetchCurrentUser(): Promise<UserResponse> {
  const { data } = await apiClient.get<UserResponse>('/api/v1/users/me');
  return data;
}

export async function updateCurrentUser(payload: UserUpdate): Promise<UserResponse> {
  const { data } = await apiClient.put<UserResponse>('/api/v1/users/me', payload);
  return data;
}
