import { apiClient } from './api';
import type { PageResponse } from '../types/api';
import type { RequirementRequest, RequirementResponse } from '../types/trade';

export async function fetchMyRequirements(
  page = 0,
  size = 12
): Promise<PageResponse<RequirementResponse>> {
  const { data } = await apiClient.get<PageResponse<RequirementResponse>>('/api/v1/requirements', {
    params: { page, size },
  });
  return data;
}

export async function fetchRequirement(id: string): Promise<RequirementResponse> {
  const { data } = await apiClient.get<RequirementResponse>(`/api/v1/requirements/${id}`);
  return data;
}

export async function createRequirementDraft(
  payload: RequirementRequest
): Promise<RequirementResponse> {
  const { data } = await apiClient.post<RequirementResponse>('/api/v1/requirements', payload);
  return data;
}

export async function updateRequirement(
  id: string,
  payload: RequirementRequest
): Promise<RequirementResponse> {
  const { data } = await apiClient.put<RequirementResponse>(`/api/v1/requirements/${id}`, payload);
  return data;
}

export async function publishRequirement(id: string): Promise<RequirementResponse> {
  const { data } = await apiClient.post<RequirementResponse>(`/api/v1/requirements/${id}/publish`, {
    confirmed: true,
  });
  return data;
}

export async function closeRequirement(id: string): Promise<RequirementResponse> {
  const { data } = await apiClient.post<RequirementResponse>(`/api/v1/requirements/${id}/close`);
  return data;
}
