import { apiClient } from './api';
import type { PageResponse, UserStatus } from '../types/api';
import type { PlatformStats } from '../types/admin';
import type { UserResponse } from '../types/auth';
import type { ListingResponse } from '../types/trade';

export async function fetchAdminStats(signal?: AbortSignal): Promise<PlatformStats> {
  const { data } = await apiClient.get<PlatformStats>('/api/v1/admin/stats', { signal });
  return data;
}

export async function fetchAdminUsers(
  page = 0,
  size = 15,
  signal?: AbortSignal
): Promise<PageResponse<UserResponse>> {
  const { data } = await apiClient.get<PageResponse<UserResponse>>('/api/v1/admin/users', {
    params: { page, size },
    signal,
  });
  return data;
}

export async function updateAdminUserStatus(
  userId: string,
  status: UserStatus
): Promise<UserResponse> {
  const { data } = await apiClient.patch<UserResponse>(`/api/v1/admin/users/${userId}`, {
    status,
  });
  return data;
}

export async function fetchAdminListings(
  page = 0,
  size = 15,
  signal?: AbortSignal
): Promise<PageResponse<ListingResponse>> {
  const { data } = await apiClient.get<PageResponse<ListingResponse>>('/api/v1/admin/listings', {
    params: { page, size },
    signal,
  });
  return data;
}

export async function removeAdminListing(
  listingId: string,
  reason: string
): Promise<ListingResponse> {
  const { data } = await apiClient.post<ListingResponse>(
    `/api/v1/admin/listings/${listingId}/remove`,
    { reason }
  );
  return data;
}
