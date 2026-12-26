import type { MaterialCategory, MaterialUnit, QualityGrade } from './api';

export type MarketplaceSort = 'newest' | 'price_asc' | 'price_desc' | 'quantity_desc';

export interface ListingSummary {
  id: string;
  businessId: string;
  businessName: string;
  category: MaterialCategory;
  material: string;
  unit: MaterialUnit;
  availableQuantity: string;
  pricePerUnit: string;
  quality: QualityGrade;
  location: string;
  hasImage: boolean;
  imageUrl: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface MarketplaceQuery {
  q?: string;
  category?: MaterialCategory | '';
  minPrice?: string;
  maxPrice?: string;
  minQuantity?: string;
  minQuality?: QualityGrade | '';
  city?: string;
  sort?: MarketplaceSort;
  page?: number;
  size?: number;
}
