import type { MaterialUnit } from './api';
import type { ListingSummary } from './marketplace';
import type { DealResponse, OfferResponse } from './negotiation';
import type { RequirementResponse } from './trade';

export interface UnitQuantity {
  unit: MaterialUnit;
  availableQuantity: string;
}

export interface SupplierDashboardSummary {
  totalListings: number;
  activeListings: number;
  availableQuantityByUnit: UnitQuantity[];
  receivedPendingOffers: number;
  confirmedDeals: number;
  completedDeals: number;
  recentListings: ListingSummary[];
  recentPendingOffers: OfferResponse[];
  recentActiveDeals: DealResponse[];
}

export interface BuyerDashboardSummary {
  activeRequirements: number;
  distinctEligibleMatches: number;
  receivedPendingOffers: number;
  confirmedDeals: number;
  completedDeals: number;
  recentRequirements: RequirementResponse[];
  recentPendingOffers: OfferResponse[];
  recentActiveDeals: DealResponse[];
}

export interface DashboardResponse {
  supplier: SupplierDashboardSummary;
  buyer: BuyerDashboardSummary;
}
