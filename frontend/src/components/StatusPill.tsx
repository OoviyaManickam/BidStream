type Variant = 'success' | 'warning' | 'danger' | 'neutral'

const SUCCESS = ['WON', 'UP', 'OK', 'DEDUCTED', 'ELIGIBLE']
const WARNING = ['NO_BID', 'HALF_OPEN', 'DEGRADED', 'PENDING_RETRY']
const DANGER = ['DOWN', 'INSUFFICIENT_BUDGET', 'BUDGET_EXHAUSTED', 'INELIGIBLE', 'OPEN']

export function statusVariant(status: string): Variant {
  const s = status.toUpperCase()
  if (SUCCESS.includes(s)) return 'success'
  if (WARNING.includes(s)) return 'warning'
  if (DANGER.includes(s)) return 'danger'
  return 'neutral'
}

const CLASSES: Record<Variant, string> = {
  success: 'bg-success/15 text-success',
  warning: 'bg-warning/15 text-warning',
  danger: 'bg-danger/15 text-danger',
  neutral: 'bg-border text-muted',
}

export function StatusPill({ status }: { status: string }) {
  return (
    <span className={`inline-block rounded-full px-2.5 py-1 text-[10px] font-semibold ${CLASSES[statusVariant(status)]}`}>
      {status}
    </span>
  )
}
