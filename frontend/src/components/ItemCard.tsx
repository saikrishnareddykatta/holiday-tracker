import { useState } from "react";
import { money, rangeLabel, timeAgo } from "../format";
import { STOCK_LABELS, type Item, type StockStatus } from "../types";

interface Props {
  item: Item;
  onEdit: () => void;
  onDelete: () => void;
  onStockChange: (status: StockStatus) => void;
  onToggleWatch: () => void;
  onRefresh: () => Promise<void>;
}

const stockClass: Record<StockStatus, string> = {
  IN_STOCK: "pill ok",
  OUT_OF_STOCK: "pill bad",
  UNKNOWN: "pill muted",
};

export function ItemCard({ item, onEdit, onDelete, onStockChange, onToggleWatch, onRefresh }: Props) {
  const [checking, setChecking] = useState(false);
  const linked = item.source != null;
  const hasPrice = item.currentPrice != null;

  async function checkNow() {
    setChecking(true);
    try {
      await onRefresh();
    } finally {
      setChecking(false);
    }
  }

  return (
    <li className="card">
      <span className="thumb" aria-hidden>
        {item.imageUrl ? <img src={item.imageUrl} alt="" /> : item.name.charAt(0)}
      </span>

      <div className="card-main">
        <h3>
          {item.url ? (
            <a href={item.url} target="_blank" rel="noopener noreferrer">{item.name}</a>
          ) : (
            item.name
          )}
        </h3>
        <p className="range">Target: {rangeLabel(item.minPrice, item.maxPrice)}</p>
        <p className="meta">
          {linked ? (
            <>
              {item.storeName} · checked {timeAgo(item.lastCheckedAt)}
            </>
          ) : (
            "Not linked to a store"
          )}
        </p>
      </div>

      <div className="card-price">
        <span className="price">{money(item.currentPrice)}</span>
        {hasPrice && (
          <span className={item.inPriceRange ? "pill ok" : "pill warn"}>
            {item.inPriceRange ? "In range" : "Out of range"}
          </span>
        )}
      </div>

      <div className="card-stock">
        <span className={stockClass[item.stockStatus]}>{STOCK_LABELS[item.stockStatus]}</span>
        {linked ? (
          <button className="btn small" onClick={checkNow} disabled={checking}>
            {checking ? "Checking…" : "↻ Check now"}
          </button>
        ) : (
          <select
            aria-label={`Stock status for ${item.name}`}
            value={item.stockStatus}
            onChange={(e) => onStockChange(e.target.value as StockStatus)}
          >
            {(Object.keys(STOCK_LABELS) as StockStatus[]).map((s) => (
              <option key={s} value={s}>{STOCK_LABELS[s]}</option>
            ))}
          </select>
        )}
      </div>

      <div className="card-actions">
        <button
          className={item.restockWatch ? "btn watch on" : "btn watch"}
          aria-pressed={item.restockWatch}
          onClick={onToggleWatch}
          title={item.restockWatch ? "Stop restock alerts" : "Alert me when back in stock"}
        >
          {item.restockWatch ? "🔔 Watching" : "🔕 Watch"}
        </button>
        <button className="btn ghost" onClick={onEdit}>Edit</button>
        <button className="btn ghost danger" onClick={onDelete}>Delete</button>
      </div>
    </li>
  );
}
