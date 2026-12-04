import { useEffect, useState } from 'react'
import { getHistory, getWallet, addFunds, type History } from '../lib/liveClient'
import { useAuth } from '../store/auth'
import { Panel } from '../components/Panel'
import { StatTile } from '../components/StatTile'
import { EmptyState } from '../components/EmptyState'
import { Button } from '../components/Button'
import { money } from '../lib/format'

export default function Profile() {
  const username = useAuth((s) => s.username)
  const [history, setHistory] = useState<History | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [balance, setBalance] = useState<number | null>(null)
  const [topUp, setTopUp] = useState('1000')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    getHistory().then(setHistory).catch((e) => setError(e.message))
    getWallet().then((w) => setBalance(w.balance)).catch((e) => setError(e.message))
  }, [])

  const bids = history?.bids ?? []
  const wins = history?.wins ?? []
  const totalWon = wins.reduce((s, w) => s + w.amount, 0)

  async function onAddFunds() {
    const amt = Number(topUp)
    if (!Number.isFinite(amt) || amt <= 0) { setError('Enter a positive amount'); return }
    setBusy(true)
    try {
      const w = await addFunds(amt)
      setBalance(w.balance)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Top-up failed')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div>
      <header className="mb-5">
        <h1 className="text-[22px] font-semibold">Profile</h1>
        <p className="mt-1 text-[13px] text-muted">Signed in as <span className="text-text">{username}</span> · your verified bidding log</p>
      </header>

      {error && <p className="mb-3 text-[12px] text-danger">{error}</p>}

      <div className="mb-[18px] grid grid-cols-2 gap-[14px] md:grid-cols-4">
        <StatTile label="Balance" value={balance == null ? '—' : money(balance)} detail="available to bid" detailTone={balance != null && balance > 0 ? 'up' : 'muted'} />
        <StatTile label="Bids placed" value={String(bids.length)} detail="all auctions" />
        <StatTile label="Auctions won" value={String(wins.length)} detail="settled" detailTone={wins.length ? 'up' : 'muted'} />
        <StatTile label="Total won value" value={money(totalWon)} detail="winning bids" />
      </div>

      <div className="mb-[18px]">
        <Panel title="Add funds">
          <div className="flex items-end gap-2">
            <label className="flex-1 max-w-[220px]">
              <span className="mb-1.5 block text-[11px] uppercase tracking-wide text-muted">Amount ($)</span>
              <input
                type="number"
                className="w-full rounded-lg border border-border bg-bg px-3 py-2 font-mono text-sm text-text outline-none focus:border-accent"
                value={topUp}
                min={1}
                onChange={(e) => setTopUp(e.target.value)}
              />
            </label>
            <Button onClick={onAddFunds} disabled={busy}>{busy ? '…' : 'Add funds'}</Button>
          </div>
        </Panel>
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
