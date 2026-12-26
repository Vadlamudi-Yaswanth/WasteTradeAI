import type { UserRole, UserStatus } from './api';

export interface RegisterRequest {
  name: string;
  email: string;
  password: string;
  businessName: string;
  address: string;
  city: string;
  state: string;
  postalCode: string;
  latitude?: string | null;
  longitude?: string | null;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface UserResponse {
  id: string;
  businessId: string;
  businessName: string;
  name: string;
  email: string;
  role: UserRole;
  status: UserStatus;
  createdAt: string;
  updatedAt: string;
}

export interface SessionResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserResponse;
}

export interface UserUpdate {
  name: string;
}

export interface BusinessResponse {
  id: string;
  name: string;
  address: string;
  city: string;
  state: string;
  postalCode: string;
  latitude: string | null;
  longitude: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface BusinessUpdate {
  name: string;
  address: string;
  city: string;
  state: string;
  postalCode: string;
  latitude?: string | null;
  longitude?: string | null;
}
