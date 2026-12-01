import type { ReactNode } from 'react'

export function Panel({ title, note, children }: { title: string; note?: string; children: ReactNode }) {
  return (
    <div className="rounded-2xl bg-surface p-[18px] shadow-elevated border border-border">
      <h3 className="mb-3.5 flex items-center justify-between text-sm font-semibold">
        <span>{title}</span>
        {note && <span className="text-[11px] font-medium text-muted">{note}</span>}
      </h3>
      {children}
    </div>
  )
}
