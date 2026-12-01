export function money(v: number | null | undefined): string {
  if (v === null || v === undefined || Number.isNaN(v)) return '—'
  return `$${v.toFixed(2)}`
}

export function percent(v: number): number {
  if (Number.isNaN(v)) return 0
  return Math.round(Math.min(100, Math.max(0, v)))
}
