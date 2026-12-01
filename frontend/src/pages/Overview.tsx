import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getKnownCampaigns, getImpressions } from '../lib/apiClient'
import { useSession } from '../store/session'
import type { Campaign, Impression } from '../types'
import { StatTile } from '../components/StatTile'
import { Panel } from '../components/Panel'
import { StatusPill } from '../components/StatusPill'
import { BudgetBar } from '../components/BudgetBar'
import { Button } from '../components/Button'
import { EmptyState } from '../components/EmptyState'
import { money } from '../lib/format'

export default function Overview() {
  const [campaigns, setCampaigns] = useState<Campaign[]>([])
  const [impressions, setImpressions] = useState<Impression[]>([])
  const bids = useSession((s) => s.bids)

  useEffect(() => {
    void (async () => {
      setCampaigns(await getKnownCampaigns())
      setImpressions(await getImpressions())
    })()
  }, [])

  const activeCount = campaigns.filter((c) => c.active).length
  const totalSpend = campaigns.reduce((sum, c) => sum + (c.dailyBudget - c.remainingBudget), 0)
  const wins = bids.filter((b) => b.status === 'WON').length
  const winRate = bids.length ? Math.round((wins / bids.length) * 100) : 0
  const topSpenders = [...campaigns]
    .sort((a, b) => (b.dailyBudget - b.remainingBudget) - (a.dailyBudget - a.remainingBudget))
    .slice(0, 4)

  return (
    <div>
      <header className="mb-[22px] flex items-start justify-between">
        <div>
          <h1 className="text-[22px] font-semibold">Overview</h1>
          <p className="mt-1 text-[13px] text-muted">Your bidding activity and campaign budgets at a glance</p>
        </div>
        <Link to="/bid-requests"><Button>+ New bid request</Button></Link>
      </header>

      <div className="mb-[22px] grid grid-cols-2 gap-[14px] md:grid-cols-4">
        <StatTile label="Active campaigns" value={String(activeCount)} detail="seeded" detailTone="muted" />
        <StatTile label="Impressions logged" value={String(impressions.length)} detail="all time" detailTone="muted" />
        <StatTile label="Total spend" value={money(totalSpend)} detail={`across ${campaigns.length} campaigns`} detailTone="muted" />
        <StatTile label="Win rate · session" value={`${winRate}%`} detail={`${bids.length - wins} no-bids`} detailTone={winRate >= 50 ? 'up' : 'down'} />
      </div>

      <div className="grid grid-cols-1 gap-[18px] lg:grid-cols-[1.3fr_1fr]">
        <Panel title="Recent bid activity" note="this session">
          {bids.length === 0 ? (
            <EmptyState message="Submit a bid request to see activity here." />
          ) : (
            bids.slice(0, 6).map((b) => (
              <div key={b.requestId} className="flex items-center justify-between border-b border-border py-2.5 last:border-0">
                <span className="font-mono text-[12.5px]">{b.requestId}</span>
                <div className="flex items-center gap-2">
                  <StatusPill status={b.status} />
                  <span className="font-mono text-[12px] text-muted">{b.campaignId ?? ''} {money(b.bidAmount)}</span>
                </div>
              </div>
            ))
          )}
        </Panel>

        <Panel title="Campaign budgets" note="top spenders">
          {topSpenders.map((c) => (
            <div key={c.id} className="border-b border-border py-2.5 last:border-0">
              <div className="mb-1.5 flex justify-between text-[12.5px]">
                <span className="font-mono">{c.id}</span>
                <span className="font-mono text-muted">{money(c.remainingBudget)} / {money(c.dailyBudget)}</span>
              </div>
              <BudgetBar daily={c.dailyBudget} remaining={c.remainingBudget} />
            </div>
          ))}
        </Panel>
      </div>
    </div>
  )
}
