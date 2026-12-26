import type { UserStatus } from './api';

export interface AccountStatusRequest {
  status: UserStatus;
}

export interface RemovalRequest {
  reason: string;
}

export interface PlatformStats {
  totalBusinesses: number;
  totalUsers: number;
  activeUsers: number;
  disabledUsers: number;
  totalListings: number;
  activeListings: number;
  removedListings: number;
  activeRequirements: number;
  confirmedDeals: number;
  completedDeals: number;
}
