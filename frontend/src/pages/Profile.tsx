import { useEffect, useState } from 'react'
import { getHistory, type History } from '../lib/liveClient'
import { useAuth } from '../store/auth'
import { Panel } from '../components/Panel'
import { StatTile } from '../components/StatTile'
import { EmptyState } from '../components/EmptyState'
import { money } from '../lib/format'

export default function Profile() {
  const username = useAuth((s) => s.username)
  const [history, setHistory] = useState<History | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    getHistory().then(setHistory).catch((e) => setError(e.message))
  }, [])

  const bids = history?.bids ?? []
  const wins = history?.wins ?? []
  const totalWon = wins.reduce((s, w) => s + w.amount, 0)

  return (
    <div>
      <header className="mb-5">
        <h1 className="text-[22px] font-semibold">Profile</h1>
        <p className="mt-1 text-[13px] text-muted">Signed in as <span className="text-text">{username}</span> · your verified bidding log</p>
      </header>

      {error && <p className="mb-3 text-[12px] text-danger">{error}</p>}

      <div className="mb-[18px] grid grid-cols-2 gap-[14px] md:grid-cols-3">
        <StatTile label="Bids placed" value={String(bids.length)} detail="all auctions" />
        <StatTile label="Auctions won" value={String(wins.length)} detail="settled" detailTone={wins.length ? 'up' : 'muted'} />
        <StatTile label="Total won value" value={money(totalWon)} detail="winning bids" />
      </div>

      <div className="grid grid-cols-1 gap-[18px] lg:grid-cols-2">
        <Panel title="Auctions won" note="verified">
          {wins.length === 0 ? (
            <EmptyState message="No wins yet." />
          ) : (
            wins.map((w) => (
              <div key={w.auctionId} className="flex items-center justify-between border-b border-border/50 py-2 last:border-0">
                <span className="text-[12.5px]">{w.campaignName}</span>
                <span className="font-mono text-[12.5px] text-success">{money(w.amount)}</span>
              </div>
            ))
          )}
        </Panel>

        <Panel title="Bid history" note={`${bids.length} bids`}>
          {bids.length === 0 ? (
            <EmptyState message="No bids placed yet." />
          ) : (
            <div className="max-h-[360px] overflow-y-auto">
              {bids.map((b, i) => (
                <div key={i} className="flex items-center justify-between border-b border-border/50 py-2 last:border-0">
                  <div className="text-[12.5px]">
                    {b.campaignName}
                    <span className="ml-2 font-mono text-[11px] text-muted">{new Date(b.at).toLocaleTimeString()}</span>
                  </div>
                  <span className="font-mono text-[12.5px]">{money(b.amount)}</span>
                </div>
              ))}
            </div>
          )}
        </Panel>
      </div>
    </div>
  )
}
