import type {
  ListingStatus,
  MaterialCategory,
  MaterialUnit,
  QualityGrade,
  RequirementStatus,
} from './api';

export interface ListingRequest {
  category: MaterialCategory;
  material: string;
  unit: MaterialUnit;
  quantity: string;
  pricePerUnit: string;
  quality: QualityGrade;
  description: string;
  location: string;
  latitude?: string | null;
  longitude?: string | null;
  status?: ListingStatus;
}

export interface ListingResponse {
  id: string;
  businessId: string;
  businessName: string;
  createdBy: string;
  category: MaterialCategory;
  material: string;
  unit: MaterialUnit;
  remainingQuantity: string;
  reservedQuantity: string;
  availableQuantity: string;
  pricePerUnit: string;
  quality: QualityGrade;
  description: string;
  location: string;
  latitude: string | null;
  longitude: string | null;
  hasImage: boolean;
  imageUrl: string | null;
  status: ListingStatus;
  createdAt: string;
  updatedAt: string;
}

export interface ImageResponse {
  listingId: string;
  imageUrl: string;
  contentType: string;
  sizeBytes: number;
}

export interface RequirementRequest {
  category: MaterialCategory;
  material: string;
  unit: MaterialUnit;
  quantity: string;
  minimumQuality: QualityGrade;
  minPrice: string;
  maxPrice: string;
  location: string;
  latitude?: string | null;
  longitude?: string | null;
  description?: string | null;
}

export interface RequirementResponse {
  id: string;
  businessId: string;
  businessName: string;
  createdBy: string;
  category: MaterialCategory;
  material: string;
  unit: MaterialUnit;
  quantity: string;
  minimumQuality: QualityGrade;
  minPrice: string;
  maxPrice: string;
  location: string;
  latitude: string | null;
  longitude: string | null;
  description: string | null;
  status: RequirementStatus;
  createdAt: string;
  updatedAt: string;
}
