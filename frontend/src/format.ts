const currency = new Intl.NumberFormat(undefined, { style: "currency", currency: "USD" });

export const money = (n: number | null) => (n == null ? "—" : currency.format(n));

export function rangeLabel(min: number | null, max: number | null) {
  if (min == null && max == null) return "Any price";
  if (min == null) return `Up to ${money(max)}`;
  if (max == null) return `${money(min)}+`;
  return `${money(min)} – ${money(max)}`;
}

const relative = new Intl.RelativeTimeFormat(undefined, { numeric: "auto" });

/** "just now", "5 minutes ago", "yesterday"… */
export function timeAgo(iso: string | null) {
  if (!iso) return "never";
  const seconds = Math.round((new Date(iso).getTime() - Date.now()) / 1000);
  if (Math.abs(seconds) < 45) return "just now";
  const units: [Intl.RelativeTimeFormatUnit, number][] = [["day", 86400], ["hour", 3600], ["minute", 60]];
  for (const [unit, size] of units) {
    if (Math.abs(seconds) >= size) return relative.format(Math.round(seconds / size), unit);
  }
  return relative.format(seconds, "second");
}
