import { apiClient } from './api';
import type { DashboardResponse } from '../types/dashboard';

export async function fetchDashboard(signal?: AbortSignal): Promise<DashboardResponse> {
  const { data } = await apiClient.get<DashboardResponse>('/api/v1/dashboard', { signal });
  return data;
}
