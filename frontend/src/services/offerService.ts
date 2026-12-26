import { apiClient } from './api';
import type { PageResponse } from '../types/api';
import type {
  CounterRequest,
  DealResponse,
  OfferDirection,
  OfferHistoryResponse,
  OfferRequest,
  OfferResponse,
} from '../types/negotiation';

export async function createOffer(payload: OfferRequest): Promise<OfferResponse> {
  const { data } = await apiClient.post<OfferResponse>('/api/v1/offers', payload);
  return data;
}

export async function fetchOffers(
  direction: OfferDirection = 'all',
  page = 0,
  size = 12,
  signal?: AbortSignal
): Promise<PageResponse<OfferResponse>> {
  const { data } = await apiClient.get<PageResponse<OfferResponse>>('/api/v1/offers', {
    params: { direction, page, size },
    signal,
  });
  return data;
}

export async function fetchOfferHistory(
  offerId: string,
  signal?: AbortSignal
): Promise<OfferHistoryResponse> {
  const { data } = await apiClient.get<OfferHistoryResponse>(`/api/v1/offers/${offerId}`, {
    signal,
  });
  return data;
}

export async function counterOffer(
  offerId: string,
  payload: CounterRequest
): Promise<OfferResponse> {
  const { data } = await apiClient.post<OfferResponse>(
    `/api/v1/offers/${offerId}/counter`,
    payload
  );
  return data;
}

export async function acceptOffer(offerId: string): Promise<DealResponse> {
  const { data } = await apiClient.post<DealResponse>(`/api/v1/offers/${offerId}/accept`);
  return data;
}

export async function rejectOffer(offerId: string): Promise<OfferResponse> {
  const { data } = await apiClient.post<OfferResponse>(`/api/v1/offers/${offerId}/reject`);
  return data;
}

export async function withdrawOffer(offerId: string): Promise<OfferResponse> {
  const { data } = await apiClient.post<OfferResponse>(`/api/v1/offers/${offerId}/withdraw`);
  return data;
}
