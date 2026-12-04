export function money(v: number | null | undefined): string {
  if (v === null || v === undefined || Number.isNaN(v)) return '—'
  return `$${v.toFixed(2)}`
}

export function percent(v: number): number {
  if (Number.isNaN(v)) return 0
  return Math.round(Math.min(100, Math.max(0, v)))
}

// Clock-style countdown: "m:ss" under an hour, "h:mm:ss" at or above. Zero-padded.
export function duration(totalSeconds: number | null | undefined): string {
  const total = Math.max(0, Math.floor(Number(totalSeconds) || 0))
  const h = Math.floor(total / 3600)
  const m = Math.floor((total % 3600) / 60)
  const s = total % 60
  const pad = (n: number) => String(n).padStart(2, '0')
  return h > 0 ? `${h}:${pad(m)}:${pad(s)}` : `${m}:${pad(s)}`
}
