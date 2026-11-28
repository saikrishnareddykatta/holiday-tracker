import type { Item, ItemFilters, ItemInput, ProductOffer, StockStatus } from "./types";

const API = `${import.meta.env.VITE_API_URL ?? ""}/api`;

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(API + path, {
    ...init,
    headers: init?.body ? { "Content-Type": "application/json" } : undefined,
  });
  if (!res.ok) {
    // Backend returns RFC 7807 problem details: { title, detail, status }.
    let message = `Request failed (${res.status})`;
    try {
      const problem = await res.json();
      message = problem.detail ?? problem.title ?? message;
    } catch {
      /* non-JSON error body */
    }
    throw new ApiError(res.status, message);
  }
  return (res.status === 204 ? undefined : await res.json()) as T;
}

export const api = {
  list(filters: ItemFilters = {}) {
    const params = new URLSearchParams();
    if (filters.stock) params.set("stock", filters.stock);
    if (filters.watch !== undefined) params.set("watch", String(filters.watch));
    const qs = params.toString();
    return request<Item[]>(`/items${qs ? `?${qs}` : ""}`);
  },
  create(input: ItemInput) {
    return request<Item>("/items", { method: "POST", body: JSON.stringify(input) });
  },
  update(id: number, input: ItemInput) {
    return request<Item>(`/items/${id}`, { method: "PUT", body: JSON.stringify(input) });
  },
  updateStock(id: number, stockStatus: StockStatus) {
    return request<Item>(`/items/${id}/stock`, { method: "PATCH", body: JSON.stringify({ stockStatus }) });
  },
  remove(id: number) {
    return request<void>(`/items/${id}`, { method: "DELETE" });
  },
  /** Re-checks a store-linked item's price and stock now. */
  refresh(id: number) {
    return request<Item>(`/items/${id}/refresh`, { method: "POST" });
  },
  /** Searches every connected store. */
  searchProducts(query: string) {
    return request<ProductOffer[]>(`/products/search?q=${encodeURIComponent(query)}`);
  },
};
