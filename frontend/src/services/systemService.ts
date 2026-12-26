import { apiClient } from './api';

export async function checkServiceAvailability(signal?: AbortSignal): Promise<boolean> {
  await apiClient.get<string>('/', {
    signal,
    responseType: 'text',
    headers: { Accept: 'text/plain, */*' },
  });
  return true;
}
