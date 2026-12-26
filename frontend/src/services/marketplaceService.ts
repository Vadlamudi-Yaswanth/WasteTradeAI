import { apiClient } from './api';
import type { PageResponse } from '../types/api';
import type { ListingSummary, MarketplaceQuery } from '../types/marketplace';

export async function searchMarketplace(
  query: MarketplaceQuery,
  signal?: AbortSignal
): Promise<PageResponse<ListingSummary>> {
  const params: Record<string, string | number> = {
    page: query.page ?? 0,
    size: query.size ?? 12,
    sort: query.sort ?? 'newest',
  };

  if (query.q?.trim()) params.q = query.q.trim();
  if (query.category) params.category = query.category;
  if (query.minPrice?.trim()) params.minPrice = query.minPrice.trim();
  if (query.maxPrice?.trim()) params.maxPrice = query.maxPrice.trim();
  if (query.minQuantity?.trim()) params.minQuantity = query.minQuantity.trim();
  if (query.minQuality) params.minQuality = query.minQuality;
  if (query.city?.trim()) params.city = query.city.trim();

  const { data } = await apiClient.get<PageResponse<ListingSummary>>('/api/v1/marketplace', {
    params,
    signal,
  });
  return data;
}
