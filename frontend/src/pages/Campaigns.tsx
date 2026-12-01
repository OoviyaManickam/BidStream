import { useEffect, useState } from 'react'
import { getKnownCampaigns, getEligibility, deductBudget } from '../lib/apiClient'
import type { Campaign } from '../types'
import { Panel } from '../components/Panel'
import { BudgetBar } from '../components/BudgetBar'
import { StatusPill } from '../components/StatusPill'
import { Button } from '../components/Button'
import { EmptyState } from '../components/EmptyState'
import { money } from '../lib/format'

export default function Campaigns() {
  const [campaigns, setCampaigns] = useState<Campaign[]>([])
  const [loading, setLoading] = useState(true)
  const [elig, setElig] = useState<Record<string, boolean>>({})

  async function load() {
    setLoading(true)
    const list = await getKnownCampaigns()
    setCampaigns(list)
    setLoading(false)
  }

  useEffect(() => { void load() }, [])

  async function checkEligibility(id: string) {
    const e = await getEligibility(id)
    setElig((prev) => ({ ...prev, [id]: e.eligible }))
  }

  async function onDeduct(id: string) {
    const amountStr = window.prompt('Deduct amount from ' + id, '2.80')
    if (!amountStr) return
    const amount = Number(amountStr)
    if (Number.isNaN(amount) || amount <= 0) return
    await deductBudget(id, amount)
    await load()
  }

  return (
    <div>
      <header className="mb-5">
        <h1 className="text-[22px] font-semibold">Campaigns</h1>
        <p className="mt-1 text-[13px] text-muted">Budgets, eligibility, and deductions across the seeded campaigns</p>
      </header>

      {loading ? (
        <EmptyState message="Loading campaigns…" />
      ) : campaigns.length === 0 ? (
        <EmptyState message="No campaigns found." />
      ) : (
        <div className="grid grid-cols-1 gap-[14px] md:grid-cols-2">
          {campaigns.map((c) => (
            <Panel key={c.id} title={c.name} note={c.id}>
              <div className="mb-2 flex items-center justify-between text-[13px]">
                <span className="font-mono text-muted">{money(c.remainingBudget)} / {money(c.dailyBudget)}</span>
                <StatusPill status={c.active ? 'ACTIVE' : 'INACTIVE'} />
              </div>
              <BudgetBar daily={c.dailyBudget} remaining={c.remainingBudget} />
              <div className="mt-3 flex items-center gap-2">
                <Button variant="ghost" onClick={() => checkEligibility(c.id)}>Check eligibility</Button>
                <Button onClick={() => onDeduct(c.id)}>Deduct</Button>
                {c.id in elig && <StatusPill status={elig[c.id] ? 'ELIGIBLE' : 'INELIGIBLE'} />}
              </div>
            </Panel>
          ))}
        </div>
      )}
    </div>
  )
}
