import { useEffect, useRef, useState, type FormEvent } from "react";
import { STOCK_LABELS, type Item, type ItemInput, type StockStatus } from "../types";

interface Props {
  /** Item being edited, or null when creating. */
  item: Item | null;
  open: boolean;
  onClose: () => void;
  onSubmit: (input: ItemInput) => Promise<void>;
}

interface FormState {
  name: string;
  url: string;
  minPrice: string;
  maxPrice: string;
  currentPrice: string;
  stockStatus: StockStatus;
  restockWatch: boolean;
}

const toField = (n: number | null) => (n == null ? "" : String(n));
const toNumber = (s: string) => (s.trim() === "" ? null : Number(s));

function initialState(item: Item | null): FormState {
  return {
    name: item?.name ?? "",
    url: item?.url ?? "",
    minPrice: toField(item?.minPrice ?? null),
    maxPrice: toField(item?.maxPrice ?? null),
    currentPrice: toField(item?.currentPrice ?? null),
    stockStatus: item?.stockStatus ?? "UNKNOWN",
    restockWatch: item?.restockWatch ?? false,
  };
}

export function ItemForm({ item, open, onClose, onSubmit }: Props) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const [form, setForm] = useState<FormState>(() => initialState(item));
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;
    if (open) {
      setForm(initialState(item));
      setError(null);
      if (!dialog.open) dialog.showModal();
    } else if (dialog.open) {
      dialog.close();
    }
  }, [open, item]);

  const set = <K extends keyof FormState>(key: K, value: FormState[K]) =>
    setForm((f) => ({ ...f, [key]: value }));

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    const input: ItemInput = {
      name: form.name.trim(),
      url: form.url.trim() || null,
      minPrice: toNumber(form.minPrice),
      maxPrice: toNumber(form.maxPrice),
      currentPrice: toNumber(form.currentPrice),
      stockStatus: form.stockStatus,
      restockWatch: form.restockWatch,
    };
    if (input.minPrice != null && input.maxPrice != null && input.minPrice > input.maxPrice) {
      setError("Min price can't be greater than max price.");
      return;
    }
    setSaving(true);
    setError(null);
    try {
      await onSubmit(input);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Something went wrong.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <dialog ref={dialogRef} className="dialog" onClose={onClose}>
      <form onSubmit={handleSubmit}>
        <h2>{item ? "Edit item" : "Add an item"}</h2>

        <label className="field">
          <span>Name</span>
          <input
            required
            maxLength={200}
            autoFocus
            value={form.name}
            onChange={(e) => set("name", e.target.value)}
            placeholder="e.g. Noise-cancelling headphones"
          />
        </label>

        <label className="field">
          <span>Product link</span>
          <input
            type="url"
            maxLength={2000}
            value={form.url}
            onChange={(e) => set("url", e.target.value)}
            placeholder="https://"
          />
        </label>

        <fieldset className="row">
          <legend>Price range you'd pay</legend>
          <label className="field">
            <span>Min</span>
            <input type="number" min={0} step="0.01" inputMode="decimal"
              value={form.minPrice} onChange={(e) => set("minPrice", e.target.value)} />
          </label>
          <label className="field">
            <span>Max</span>
            <input type="number" min={0} step="0.01" inputMode="decimal"
              value={form.maxPrice} onChange={(e) => set("maxPrice", e.target.value)} />
          </label>
          <label className="field">
            <span>Current price</span>
            <input type="number" min={0} step="0.01" inputMode="decimal"
              value={form.currentPrice} onChange={(e) => set("currentPrice", e.target.value)} />
          </label>
        </fieldset>

        <label className="field">
          <span>Stock</span>
          <select value={form.stockStatus} onChange={(e) => set("stockStatus", e.target.value as StockStatus)}>
            {(Object.keys(STOCK_LABELS) as StockStatus[]).map((s) => (
              <option key={s} value={s}>{STOCK_LABELS[s]}</option>
            ))}
          </select>
        </label>

        <label className="check">
          <input type="checkbox" checked={form.restockWatch}
            onChange={(e) => set("restockWatch", e.target.checked)} />
          <span>Alert me when it's back in stock</span>
        </label>

        {error && <p className="error" role="alert">{error}</p>}

        <div className="actions">
          <button type="button" className="btn ghost" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn primary" disabled={saving}>
            {saving ? "Saving…" : item ? "Save changes" : "Add item"}
          </button>
        </div>
      </form>
    </dialog>
  );
}
