export type UserRole = 'USER' | 'ADMIN';
export type UserStatus = 'ACTIVE' | 'DISABLED';
export type MaterialCategory = 'METAL' | 'PLASTIC' | 'TEXTILE' | 'PAPER';
export type MaterialUnit = 'KG' | 'TONNE' | 'PIECE';
export type QualityGrade = 'A' | 'B' | 'C';
export type ListingStatus = 'DRAFT' | 'ACTIVE' | 'PAUSED' | 'CLOSED' | 'REMOVED';
export type RequirementStatus = 'DRAFT' | 'ACTIVE' | 'CLOSED';
export type OfferStatus = 'PENDING' | 'SUPERSEDED' | 'ACCEPTED' | 'REJECTED' | 'WITHDRAWN';
export type DealStatus = 'CONFIRMED' | 'COMPLETED' | 'CANCELLED';

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
}

export interface ErrorResponse {
  timestamp: string;
  status: number;
  code: string;
  message: string;
  path: string;
  fieldErrors?: Record<string, string>;
}
