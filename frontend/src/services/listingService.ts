import { apiClient } from './api';
import type { PageResponse } from '../types/api';
import type { ImageResponse, ListingRequest, ListingResponse } from '../types/trade';

export async function fetchMyListings(page = 0, size = 12): Promise<PageResponse<ListingResponse>> {
  const { data } = await apiClient.get<PageResponse<ListingResponse>>('/api/v1/listings/mine', {
    params: { page, size },
  });
  return data;
}

export async function fetchListing(id: string): Promise<ListingResponse> {
  const { data } = await apiClient.get<ListingResponse>(`/api/v1/listings/${id}`);
  return data;
}

export async function createListingDraft(payload: ListingRequest): Promise<ListingResponse> {
  const { data } = await apiClient.post<ListingResponse>('/api/v1/listings', payload);
  return data;
}

export async function updateListing(id: string, payload: ListingRequest): Promise<ListingResponse> {
  const { data } = await apiClient.put<ListingResponse>(`/api/v1/listings/${id}`, payload);
  return data;
}

export async function publishListing(id: string): Promise<ListingResponse> {
  const { data } = await apiClient.post<ListingResponse>(`/api/v1/listings/${id}/publish`, {
    confirmed: true,
  });
  return data;
}

export async function closeListing(id: string): Promise<ListingResponse> {
  const { data } = await apiClient.post<ListingResponse>(`/api/v1/listings/${id}/close`);
  return data;
}

export async function deleteListingDraft(id: string): Promise<void> {
  await apiClient.delete(`/api/v1/listings/${id}`);
}

export async function uploadListingImage(
  id: string,
  file: File,
  onProgress?: (percent: number) => void
): Promise<ImageResponse> {
  const formData = new FormData();
  formData.append('file', file);
  const { data } = await apiClient.post<ImageResponse>(`/api/v1/listings/${id}/image`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (event) => {
      if (onProgress && event.total) {
        onProgress(Math.round((event.loaded * 100) / event.total));
      }
    },
  });
  return data;
}

export async function fetchListingImageBlob(id: string, signal?: AbortSignal): Promise<Blob> {
  const { data } = await apiClient.get<Blob>(`/api/v1/listings/${id}/image`, {
    responseType: 'blob',
    signal,
  });
  return data;
}
