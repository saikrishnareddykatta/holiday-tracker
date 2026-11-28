const currency = new Intl.NumberFormat(undefined, { style: "currency", currency: "USD" });

export const money = (n: number | null) => (n == null ? "—" : currency.format(n));

export function rangeLabel(min: number | null, max: number | null) {
  if (min == null && max == null) return "Any price";
  if (min == null) return `Up to ${money(max)}`;
  if (max == null) return `${money(min)}+`;
  return `${money(min)} – ${money(max)}`;
}
