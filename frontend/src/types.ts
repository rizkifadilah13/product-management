export interface User {
  id: number;
  email: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export interface Product {
  id: number;
  name: string;
  description: string | null;
  price: number;
  createdAt: string;
}

export interface ProductInput {
  name: string;
  description: string;
  price: number;
}

export interface ProductFilters {
  name: string;
  minPrice: string;
  maxPrice: string;
}
