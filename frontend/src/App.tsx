import { useCallback, useEffect, useState } from "react";
import { api } from "./api";
import { ItemCard } from "./components/ItemCard";
import { ItemForm } from "./components/ItemForm";
import { STOCK_LABELS, type Item, type ItemFilters, type ItemInput, type StockStatus } from "./types";

const toInput = (i: Item): ItemInput => ({
  name: i.name,
  url: i.url,
  minPrice: i.minPrice,
  maxPrice: i.maxPrice,
  currentPrice: i.currentPrice,
  stockStatus: i.stockStatus,
  restockWatch: i.restockWatch,
});

export default function App() {
  const [items, setItems] = useState<Item[]>([]);
  const [filters, setFilters] = useState<ItemFilters>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<Item | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setItems(await api.list(filters));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't load items.");
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    load();
  }, [load]);

  /** Runs a mutation, then reloads so server-side filters and derived fields stay correct. */
  async function mutate(action: () => Promise<unknown>) {
    try {
      await action();
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Something went wrong.");
    }
    await load();
  }

  function openCreate() {
    setEditing(null);
    setFormOpen(true);
  }

  function openEdit(item: Item) {
    setEditing(item);
    setFormOpen(true);
  }

  async function handleSubmit(input: ItemInput) {
    // Errors propagate so the form can show them inline.
    if (editing) await api.update(editing.id, input);
    else await api.create(input);
    setFormOpen(false);
    await load();
  }

  function handleDelete(item: Item) {
    if (confirm(`Delete "${item.name}"?`)) mutate(() => api.remove(item.id));
  }

  const inRange = items.filter((i) => i.inPriceRange).length;
  const watching = items.filter((i) => i.restockWatch).length;

  return (
    <div className="app">
      <header className="header">
        <div>
          <h1>Holiday Shopping Tracker</h1>
          <p className="sub">
            {items.length} item{items.length === 1 ? "" : "s"} · {inRange} in your price range · {watching} watched for restock
          </p>
        </div>
        <button className="btn primary" onClick={openCreate}>+ Add item</button>
      </header>

      <section className="filters" aria-label="Filters">
        <label>
          <span>Stock</span>
          <select
            value={filters.stock ?? ""}
            onChange={(e) =>
              setFilters((f) => ({ ...f, stock: (e.target.value || undefined) as StockStatus | undefined }))
            }
          >
            <option value="">All</option>
            {(Object.keys(STOCK_LABELS) as StockStatus[]).map((s) => (
              <option key={s} value={s}>{STOCK_LABELS[s]}</option>
            ))}
          </select>
        </label>
        <label className="check">
          <input
            type="checkbox"
            checked={filters.watch === true}
            onChange={(e) => setFilters((f) => ({ ...f, watch: e.target.checked ? true : undefined }))}
          />
          <span>Watched only</span>
        </label>
      </section>

      {error && (
        <p className="error banner" role="alert">
          {error} <button className="btn ghost" onClick={load}>Retry</button>
        </p>
      )}

      {loading && items.length === 0 ? (
        <p className="empty">Loading…</p>
      ) : items.length === 0 ? (
        <div className="empty">
          <p>{filters.stock || filters.watch ? "No items match these filters." : "Your list is empty."}</p>
          {!filters.stock && !filters.watch && (
            <button className="btn primary" onClick={openCreate}>Add your first item</button>
          )}
        </div>
      ) : (
        <ul className="list">
          {items.map((item) => (
            <ItemCard
              key={item.id}
              item={item}
              onEdit={() => openEdit(item)}
              onDelete={() => handleDelete(item)}
              onStockChange={(s) => mutate(() => api.updateStock(item.id, s))}
              onToggleWatch={() =>
                mutate(() => api.update(item.id, { ...toInput(item), restockWatch: !item.restockWatch }))
              }
              onRefresh={() => mutate(() => api.refresh(item.id))}
            />
          ))}
        </ul>
      )}

      <ItemForm item={editing} open={formOpen} onClose={() => setFormOpen(false)} onSubmit={handleSubmit} />
    </div>
  );
}
