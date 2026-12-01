interface Props {
  label: string
  value: string
  onChange: (v: string) => void
  placeholder?: string
  options?: string[]
}

export function Field({ label, value, onChange, placeholder, options }: Props) {
  const cls = 'w-full rounded-lg border border-border bg-bg px-3 py-2 text-sm text-text outline-none focus:border-accent'
  return (
    <label className="block">
      <span className="mb-1.5 block text-[11px] uppercase tracking-wide text-muted">{label}</span>
      {options ? (
        <select className={cls} value={value} onChange={(e) => onChange(e.target.value)}>
          <option value="">—</option>
          {options.map((o) => <option key={o} value={o}>{o}</option>)}
        </select>
      ) : (
        <input className={`${cls} font-mono`} value={value} placeholder={placeholder} onChange={(e) => onChange(e.target.value)} />
      )}
    </label>
  )
}
