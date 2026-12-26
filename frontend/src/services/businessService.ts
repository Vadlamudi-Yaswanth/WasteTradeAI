import { apiClient } from './api';
import type { BusinessResponse, BusinessUpdate } from '../types/auth';

export async function fetchBusiness(businessId: string): Promise<BusinessResponse> {
  const { data } = await apiClient.get<BusinessResponse>(`/api/v1/businesses/${businessId}`);
  return data;
}

export async function updateBusiness(
  businessId: string,
  payload: BusinessUpdate
): Promise<BusinessResponse> {
  const { data } = await apiClient.put<BusinessResponse>(
    `/api/v1/businesses/${businessId}`,
    payload
  );
  return data;
}
