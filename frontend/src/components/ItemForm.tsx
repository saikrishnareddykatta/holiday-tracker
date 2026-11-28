import { useEffect, useRef, useState, type FormEvent } from "react";
import { api } from "../api";
import { money } from "../format";
import { STOCK_LABELS, type Item, type ItemInput, type ProductOffer } from "../types";

interface Props {
  /** Item being edited, or null when adding a new one. */
  item: Item | null;
  open: boolean;
  onClose: () => void;
  onSubmit: (input: ItemInput) => Promise<void>;
}

/** Adding: search by name → pick a product (or keep the name only) → set price range. Editing: details only. */
type Step = "search" | "details";

interface Details {
  name: string;
  minPrice: string;
  maxPrice: string;
  currentPrice: string; // only for items without a store match
  restockWatch: boolean;
}

const toField = (n: number | null) => (n == null ? "" : String(n));
const toNumber = (s: string) => (s.trim() === "" ? null : Number(s));

const stockPill: Record<string, string> = { IN_STOCK: "pill ok", OUT_OF_STOCK: "pill bad", UNKNOWN: "pill muted" };

function detailsFrom(item: Item | null): Details {
  return {
    name: item?.name ?? "",
    minPrice: toField(item?.minPrice ?? null),
    maxPrice: toField(item?.maxPrice ?? null),
    currentPrice: toField(item?.currentPrice ?? null),
    restockWatch: item?.restockWatch ?? false,
  };
}

export function ItemForm({ item, open, onClose, onSubmit }: Props) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const [step, setStep] = useState<Step>("search");
  const [query, setQuery] = useState("");
  const [lastQuery, setLastQuery] = useState<string | null>(null);
  const [results, setResults] = useState<ProductOffer[]>([]);
  const [searching, setSearching] = useState(false);
  const [selected, setSelected] = useState<ProductOffer | null>(null);
  const [details, setDetails] = useState<Details>(() => detailsFrom(item));
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;
    if (open) {
      setStep(item ? "details" : "search");
      setQuery("");
      setLastQuery(null);
      setResults([]);
      setSelected(null);
      setDetails(detailsFrom(item));
      setError(null);
      if (!dialog.open) dialog.showModal();
    } else if (dialog.open) {
      dialog.close();
    }
  }, [open, item]);

  const set = <K extends keyof Details>(key: K, value: Details[K]) => setDetails((d) => ({ ...d, [key]: value }));

  async function runSearch() {
    const q = query.trim();
    if (q.length < 2) {
      setError("Type at least 2 characters.");
      return;
    }
    setSearching(true);
    setError(null);
    try {
      setResults(await api.searchProducts(q));
      setLastQuery(q);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Search failed.");
    } finally {
      setSearching(false);
    }
  }

  function pick(offer: ProductOffer) {
    setSelected(offer);
    setDetails((d) => ({ ...d, name: offer.title }));
    setStep("details");
  }

  function keepNameOnly() {
    setSelected(null);
    setDetails((d) => ({ ...d, name: lastQuery ?? query.trim() }));
    setStep("details");
  }

  async function save() {
    const input: ItemInput = {
      name: details.name.trim(),
      minPrice: toNumber(details.minPrice),
      maxPrice: toNumber(details.maxPrice),
      restockWatch: details.restockWatch,
      // For store-linked items the server owns url/price/stock and ignores these.
      url: item?.url ?? null,
      currentPrice: isLinked ? null : toNumber(details.currentPrice),
      stockStatus: item?.stockStatus ?? "UNKNOWN",
      ...(selected ? { source: selected.source, productId: selected.productId } : {}),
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

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    if (step === "search") runSearch();
    else save();
  }

  const isLinked = selected != null || (item?.source ?? null) != null;
  const linkedSummary = selected
    ? { title: selected.title, store: selected.storeName, price: selected.price, stock: selected.stockStatus }
    : item?.source
      ? { title: item.name, store: item.storeName, price: item.currentPrice, stock: item.stockStatus }
      : null;

  return (
    <dialog ref={dialogRef} className="dialog" onClose={onClose}>
      <form onSubmit={handleSubmit}>
        <h2>{item ? "Edit item" : "Add an item"}</h2>

        {step === "search" ? (
          <>
            <label className="field">
              <span>What are you shopping for?</span>
              <div className="search-row">
                <input
                  autoFocus
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="e.g. wireless headphones"
                  aria-label="Product name"
                />
                <button type="submit" className="btn primary" disabled={searching}>
                  {searching ? "Searching…" : "Search"}
                </button>
              </div>
            </label>

            {lastQuery != null && (
              <div className="results" aria-live="polite">
                {results.length === 0 ? (
                  <p className="empty-small">No products found for “{lastQuery}”.</p>
                ) : (
                  <>
                    <p className="hint">{results.length} result{results.length === 1 ? "" : "s"} across stores. Pick the one you want to track.</p>
                    <ul className="result-list">
                      {results.map((r) => (
                        <li key={`${r.source}:${r.productId}`}>
                          <button type="button" className="result" onClick={() => pick(r)}>
                            <span className="thumb" aria-hidden>
                              {r.imageUrl ? <img src={r.imageUrl} alt="" /> : r.title.charAt(0)}
                            </span>
                            <span className="result-main">
                              <span className="result-title">{r.title}</span>
                              <span className="result-store">{r.storeName}</span>
                            </span>
                            <span className="result-side">
                              <span className="price">{money(r.price)}</span>
                              <span className={stockPill[r.stockStatus]}>{STOCK_LABELS[r.stockStatus]}</span>
                            </span>
                          </button>
                        </li>
                      ))}
                    </ul>
                  </>
                )}
                <button type="button" className="btn link" onClick={keepNameOnly}>
                  Can't find it? Add “{lastQuery}” without a store match
                </button>
              </div>
            )}
          </>
        ) : (
          <>
            {linkedSummary ? (
              <div className="picked">
                <div>
                  <div className="result-title">{linkedSummary.title}</div>
                  <div className="result-store">
                    {linkedSummary.store} · {money(linkedSummary.price)} ·{" "}
                    <span className={stockPill[linkedSummary.stock]}>{STOCK_LABELS[linkedSummary.stock]}</span>
                  </div>
                </div>
                {!item && (
                  <button type="button" className="btn ghost" onClick={() => setStep("search")}>Change</button>
                )}
              </div>
            ) : (
              !item && (
                <div className="picked">
                  <div className="result-store">Not linked to a store: price and stock won't update automatically.</div>
                  <button type="button" className="btn ghost" onClick={() => setStep("search")}>Search again</button>
                </div>
              )
            )}

            <label className="field">
              <span>Name on your list</span>
              <input required maxLength={200} value={details.name} onChange={(e) => set("name", e.target.value)} />
            </label>

            <fieldset className="row">
              <legend>Price range you'd pay</legend>
              <label className="field">
                <span>Min</span>
                <input type="number" min={0} step="0.01" inputMode="decimal"
                  value={details.minPrice} onChange={(e) => set("minPrice", e.target.value)} />
              </label>
              <label className="field">
                <span>Max</span>
                <input type="number" min={0} step="0.01" inputMode="decimal"
                  value={details.maxPrice} onChange={(e) => set("maxPrice", e.target.value)} />
              </label>
              {!isLinked && (
                <label className="field">
                  <span>Price you saw (optional)</span>
                  <input type="number" min={0} step="0.01" inputMode="decimal"
                    value={details.currentPrice} onChange={(e) => set("currentPrice", e.target.value)} />
                </label>
              )}
            </fieldset>

            <label className="check">
              <input type="checkbox" checked={details.restockWatch}
                onChange={(e) => set("restockWatch", e.target.checked)} />
              <span>Alert me when it's back in stock</span>
            </label>
          </>
        )}

        {error && <p className="error" role="alert">{error}</p>}

        <div className="actions">
          <button type="button" className="btn ghost" onClick={onClose}>Cancel</button>
          {step === "details" && (
            <button type="submit" className="btn primary" disabled={saving}>
              {saving ? "Saving…" : item ? "Save changes" : "Add to my list"}
            </button>
          )}
        </div>
      </form>
    </dialog>
  );
}
