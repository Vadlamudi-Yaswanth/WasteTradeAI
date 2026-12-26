import type { ListingSummary } from './marketplace';

export interface ScoreFactor {
  key: string;
  label: string;
  points: number;
  maxPoints: number;
  included: boolean;
  detail: string;
}

export interface MatchResponse {
  listing: ListingSummary;
  score: number;
  distanceKm: string | null;
  distanceKnown: boolean;
  factors: ScoreFactor[];
}
