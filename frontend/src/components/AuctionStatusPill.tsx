const MAP: Record<string, string> = {
  OPEN: 'bg-success/15 text-success',
  SCHEDULED: 'bg-warning/15 text-warning',
  CLOSED: 'bg-border text-muted',
}

const LABEL: Record<string, string> = {
  OPEN: 'LIVE',
  SCHEDULED: 'SCHEDULED',
  CLOSED: 'CLOSED',
}

export function AuctionStatusPill({ status }: { status: string }) {
  return (
    <span className={`inline-block rounded-full px-2.5 py-1 text-[10px] font-semibold ${MAP[status] ?? 'bg-border text-muted'}`}>
      {LABEL[status] ?? status}
    </span>
  )
}
