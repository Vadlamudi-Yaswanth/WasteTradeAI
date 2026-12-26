import type {
  DealStatus,
  ListingStatus,
  MaterialCategory,
  MaterialUnit,
  OfferStatus,
} from './api';

export type OfferDirection = 'all' | 'sent' | 'received';

export interface OfferRequest {
  listingId: string;
  requirementId?: string | null;
  quantity: string;
  pricePerUnit: string;
}

export interface CounterRequest {
  quantity: string;
  pricePerUnit: string;
}

export interface OfferResponse {
  id: string;
  listingId: string;
  listingMaterial: string;
  listingCategory: MaterialCategory;
  listingUnit: MaterialUnit;
  listingStatus: ListingStatus;
  supplierBusinessId: string;
  supplierBusinessName: string;
  buyerBusinessId: string;
  buyerBusinessName: string;
  requirementId: string | null;
  previousOfferId: string | null;
  createdById: string;
  createdByName: string;
  createdByBusinessId: string;
  createdByBusinessName: string;
  quantity: string;
  pricePerUnit: string;
  totalValue: string;
  status: OfferStatus;
  dealId: string | null;
  createdAt: string;
}

export interface OfferHistoryResponse {
  currentOfferId: string;
  listingId: string;
  listingMaterial: string;
  listingUnit: MaterialUnit;
  listingStatus: ListingStatus;
  supplierBusinessId: string;
  supplierBusinessName: string;
  buyerBusinessId: string;
  buyerBusinessName: string;
  requirementId: string | null;
  revisions: OfferResponse[];
}

export interface DealResponse {
  id: string;
  offerId: string;
  listingId: string;
  listingMaterial: string;
  listingCategory: MaterialCategory;
  listingUnit: MaterialUnit;
  listingStatus: ListingStatus;
  supplierBusinessId: string;
  supplierBusinessName: string;
  buyerBusinessId: string;
  buyerBusinessName: string;
  quantity: string;
  pricePerUnit: string;
  totalValue: string;
  remainingQuantity: string;
  reservedQuantity: string;
  availableQuantity: string;
  status: DealStatus;
  createdAt: string;
  updatedAt: string;
}
