import { apiClient } from './api';
import type {
  DraftInput,
  DraftResponse,
  ExplanationResponse,
  MatchExplanationRequest,
  TranscriptResponse,
  TranslateRequest,
  TranslateResponse,
} from '../types/ai';

export async function transcribeAudio(
  audio: Blob,
  filename: string,
  languageCode?: string,
  signal?: AbortSignal
): Promise<TranscriptResponse> {
  const formData = new FormData();
  formData.append('audio', audio, filename);
  const { data } = await apiClient.post<TranscriptResponse>('/api/v1/ai/transcribe', formData, {
    params: languageCode ? { languageCode } : undefined,
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 50000,
    signal,
  });
  return data;
}

export async function translateText(
  payload: TranslateRequest,
  signal?: AbortSignal
): Promise<TranslateResponse> {
  const { data } = await apiClient.post<TranslateResponse>('/api/v1/ai/translate', payload, {
    timeout: 50000,
    signal,
  });
  return data;
}

export async function extractDraft(
  payload: DraftInput,
  signal?: AbortSignal
): Promise<DraftResponse> {
  const { data } = await apiClient.post<DraftResponse>('/api/v1/ai/draft', payload, {
    timeout: 50000,
    signal,
  });
  return data;
}

export async function explainMatch(
  payload: MatchExplanationRequest,
  signal?: AbortSignal
): Promise<ExplanationResponse> {
  const { data } = await apiClient.post<ExplanationResponse>('/api/v1/ai/explain', payload, {
    timeout: 50000,
    signal,
  });
  return data;
}
