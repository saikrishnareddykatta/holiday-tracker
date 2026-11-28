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
}

export interface ItemFilters {
  stock?: StockStatus;
  watch?: boolean;
}
