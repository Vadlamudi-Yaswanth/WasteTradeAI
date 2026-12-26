import type { MaterialCategory, MaterialUnit, QualityGrade } from './api';

export type DraftTargetType = 'LISTING' | 'REQUIREMENT';

export interface TranscriptResponse {
  transcript: string;
  languageCode: string;
  warnings: string[];
}

export interface TranslateRequest {
  text: string;
  sourceLanguageCode: string;
  targetLanguageCode: string;
}

export interface TranslateResponse {
  originalText: string;
  translatedText: string;
  sourceLanguageCode: string;
  targetLanguageCode: string;
}

export interface DraftInput {
  targetType: DraftTargetType;
  text: string;
}

export interface DraftResponse {
  targetType: DraftTargetType;
  category: MaterialCategory | null;
  material: string | null;
  unit: MaterialUnit | null;
  quantity: string | null;
  pricePerUnit: string | null;
  minPrice: string | null;
  maxPrice: string | null;
  quality: QualityGrade | null;
  location: string | null;
  description: string | null;
  suggestedFields: string[];
  warnings: string[];
}

export interface MatchExplanationRequest {
  requirementId: string;
  listingId: string;
}

export interface ExplanationResponse {
  requirementId: string;
  listingId: string;
  score: number;
  explanation: string;
}

export const MAYURA_LANGUAGES = [
  { code: 'en-IN', label: 'English' },
  { code: 'hi-IN', label: 'Hindi' },
  { code: 'mr-IN', label: 'Marathi' },
  { code: 'gu-IN', label: 'Gujarati' },
  { code: 'bn-IN', label: 'Bengali' },
  { code: 'ta-IN', label: 'Tamil' },
  { code: 'te-IN', label: 'Telugu' },
  { code: 'kn-IN', label: 'Kannada' },
  { code: 'ml-IN', label: 'Malayalam' },
  { code: 'od-IN', label: 'Odia' },
  { code: 'pa-IN', label: 'Punjabi' },
] as const;
