import { apiClient } from './api';
import type { PageResponse } from '../types/api';
import type { MatchResponse } from '../types/matching';

export async function fetchMatches(
  requirementId: string,
  page = 0,
  size = 12,
  signal?: AbortSignal
): Promise<PageResponse<MatchResponse>> {
  const { data } = await apiClient.get<PageResponse<MatchResponse>>('/api/v1/matches', {
    params: { requirementId, page, size },
    signal,
  });
  return data;
}
