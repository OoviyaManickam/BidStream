import { motion } from 'framer-motion'

interface Props { label: string; value: string; detail?: string; detailTone?: 'up' | 'down' | 'muted' }
const TONE = { up: 'text-success', down: 'text-danger', muted: 'text-muted' }

export function StatTile({ label, value, detail, detailTone = 'muted' }: Props) {
  return (
    <motion.div
      className="rounded-2xl bg-surface p-4 shadow-elevated border border-border"
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.25 }}
    >
      <div className="text-[11px] uppercase tracking-wide text-muted font-medium">{label}</div>
      <div className="mt-1.5 text-[27px] font-bold font-mono">{value}</div>
      {detail && <div className={`mt-1 text-[11.5px] ${TONE[detailTone]}`}>{detail}</div>}
    </motion.div>
  )
}
