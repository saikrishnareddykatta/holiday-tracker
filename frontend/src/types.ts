export type StockStatus = "UNKNOWN" | "IN_STOCK" | "OUT_OF_STOCK";

export const STOCK_LABELS: Record<StockStatus, string> = {
  UNKNOWN: "Unknown",
  IN_STOCK: "In stock",
  OUT_OF_STOCK: "Out of stock",
};

/** Mirrors ItemResponse on the backend. */
export interface Item {
  id: number;
  name: string;
  url: string | null;
  minPrice: number | null;
  maxPrice: number | null;
  currentPrice: number | null;
  stockStatus: StockStatus;
  restockWatch: boolean;
  inPriceRange: boolean;
  /** Catalog source id; null for items added by name only. */
  source: string | null;
  productId: string | null;
  storeName: string | null;
  imageUrl: string | null;
  lastCheckedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

/** Mirrors ItemRequest on the backend. */
export interface ItemInput {
  name: string;
  url: string | null;
  minPrice: number | null;
  maxPrice: number | null;
  currentPrice: number | null;
  stockStatus: StockStatus;
  restockWatch: boolean;
  /** Set both to track a product picked from search; the server then fills price, stock and link. */
  source?: string;
  productId?: string;
}

/** A product as one store lists it, from GET /api/products/search. */
export interface ProductOffer {
  source: string;
  storeName: string;
  productId: string;
  title: string;
  url: string | null;
  imageUrl: string | null;
  price: number | null;
  stockStatus: StockStatus;
}

export interface ItemFilters {
  stock?: StockStatus;
  watch?: boolean;
}
