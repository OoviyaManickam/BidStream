import { motion } from 'framer-motion'

export function spentPercent(daily: number, remaining: number): number {
  if (!daily || daily <= 0) return 0
  const spent = daily - remaining
  const pct = (spent / daily) * 100
  return Math.round(Math.min(100, Math.max(0, pct)))
}

export function BudgetBar({ daily, remaining }: { daily: number; remaining: number }) {
  const pct = spentPercent(daily, remaining)
  return (
    <div className="h-[7px] w-full overflow-hidden rounded-md bg-border">
      <motion.div
        className="h-full rounded-md bg-accent-grad"
        initial={{ width: 0 }}
        animate={{ width: `${pct}%` }}
        transition={{ duration: 0.6, ease: 'easeOut' }}
      />
    </div>
  )
}
