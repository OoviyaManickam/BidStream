import { useEffect, useRef, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { getAuction, getEvents, getWallet, placeBid, retract, type LiveAuction, type LiveEvent } from '../lib/liveClient'
import { useAuth } from '../store/auth'
import { Panel } from '../components/Panel'
import { Button } from '../components/Button'
import { AuctionStatusPill } from '../components/AuctionStatusPill'
import { money, duration } from '../lib/format'

function statusLine(a: LiveAuction): string {
  if (a.status === 'SCHEDULED') return `Opens in ${duration(a.secondsUntilStart ?? 0)}`
  if (a.status === 'OPEN') return a.secondsLeft == null ? 'Open · waiting for first bid' : `Closing in ${duration(a.secondsLeft)} if no higher bid`
  return 'Auction closed'
}

const KIND_COLOR: Record<string, string> = {
  BID: 'text-text',
  BUYNOW: 'text-success',
  RETRACT: 'text-muted',
  OPEN: 'text-accent',
  CLOSE: 'text-warning',
}

export default function AuctionRoom() {
  const { id } = useParams()
  const auctionId = Number(id)
  const navigate = useNavigate()
  const username = useAuth((s) => s.username)

  const [auction, setAuction] = useState<LiveAuction | null>(null)
  const [events, setEvents] = useState<LiveEvent[]>([])
  const [amount, setAmount] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [balance, setBalance] = useState<number | null>(null)
  const sinceSeq = useRef(0)
  const touchedAmount = useRef(false)
  const feedRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    setEvents([])
    sinceSeq.current = 0
  }, [auctionId])

  useEffect(() => {
    let alive = true
    const poll = async () => {
      try {
        const a = await getAuction(auctionId)
        if (!alive) return
        setAuction(a)
        if (!touchedAmount.current && a.status === 'OPEN') setAmount(String(a.minNextBid))
        const fresh = await getEvents(auctionId, sinceSeq.current)
        if (!alive || fresh.length === 0) return
        sinceSeq.current = fresh[fresh.length - 1].seq
        setEvents((prev) => [...prev, ...fresh])
      } catch (e) {
        if (alive) setError(e instanceof Error ? e.message : 'Connection error')
      }
    }
    poll()
    const t = setInterval(poll, 1000)
    return () => { alive = false; clearInterval(t) }
  }, [auctionId])

  useEffect(() => {
    feedRef.current?.scrollTo({ top: feedRef.current.scrollHeight })
  }, [events])

  useEffect(() => {
    getWallet().then((w) => setBalance(w.balance)).catch(() => { /* non-fatal */ })
  }, [auctionId])

  async function onBid() {
    const amt = Number(amount)
    setError(null)
    if (!auction) return
    if (!Number.isFinite(amt) || amt < auction.minNextBid) {
      setError(`Bid must be at least ${money(auction.minNextBid)}`)
      return
    }
    setBusy(true)
    try {
      const res = await placeBid(auctionId, amt)
      if (!res.accepted) {
        setError(res.reason || 'Bid not accepted')
      } else {
        touchedAmount.current = false
        setAmount(String(res.minNextBid))
        getWallet().then((w) => setBalance(w.balance)).catch(() => {})
      }
      // Authoritative auction state refreshes on the next 1s poll.
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Bid failed')
    } finally {
      setBusy(false)
    }
  }

  async function onRetract() {
    setError(null)
    try { await retract(auctionId) } catch (e) { setError(e instanceof Error ? e.message : 'Failed') }
  }

  if (!auction) {
    return <p className="text-[13px] text-muted">Loading room…</p>
  }

  const isOpen = auction.status === 'OPEN'
  const isClosed = auction.status === 'CLOSED'
  const youLead = auction.currentHighBidder === username
  const isOwner = auction.ownerName === username

  return (
    <div>
      <button onClick={() => navigate('/live')} className="mb-3 text-[12.5px] text-muted hover:text-text">← All auctions</button>

      <header className="mb-5 flex items-start justify-between">
        <div>
          <h1 className="text-[22px] font-semibold">{auction.campaignName}</h1>
          <p className="mt-1 text-[13px] text-muted">by {auction.ownerName ?? 'unknown'} · {statusLine(auction)}</p>
        </div>
        <AuctionStatusPill status={auction.status} />
      </header>

      {auction.description && (
        <div className="mb-[18px]">
          <Panel title="About this auction">
            <p className="whitespace-pre-line text-[13px] leading-relaxed text-muted">{auction.description}</p>
          </Panel>
        </div>
      )}

      {isClosed && (
        <div className="mb-[18px] rounded-2xl border border-border bg-surface p-4 text-center shadow-elevated">
          <div className="text-[11px] uppercase tracking-wide text-muted">Winner</div>
          <div className="mt-1 text-[22px] font-bold">
            {auction.winnerName
              ? <>{auction.winnerName} · <span className="font-mono text-success">{money(auction.currentHighAmount)}</span></>
              : 'No bids — no winner'}
          </div>
        </div>
      )}

      <div className="grid grid-cols-1 gap-[18px] lg:grid-cols-[1fr_1.2fr]">
        <div className="flex flex-col gap-[18px]">
          <Panel title="Current highest bid">
            <div className="text-[34px] font-bold font-mono">
              {auction.currentHighAmount > 0 ? money(auction.currentHighAmount) : '—'}
            </div>
            <div className="mt-1 text-[13px] text-muted">
              {auction.currentHighBidder
                ? <>by <span className="text-text">{auction.currentHighBidder}</span>{youLead && ' (you)'}</>
                : 'no bids yet'}
            </div>
            <div className="mt-3 flex justify-between border-t border-border pt-3 text-[12.5px]">
              <span className="text-muted">Buy-now (instant win)</span>
              <span className="font-mono">{money(auction.buyNowPrice)}</span>
            </div>
          </Panel>

          {isOpen && isOwner && (
            <Panel title="Your auction">
              <p className="text-[13px] text-muted">You published this auction — you can't bid on it.</p>
            </Panel>
          )}

          {isOpen && !isOwner && (
            <Panel title="Place your bid" note={`balance ${balance == null ? '—' : money(balance)} · min next ${money(auction.minNextBid)}`}>
              {youLead && <p className="mb-2 text-[12px] text-success">You are the highest bidder.</p>}
              <div className="flex items-end gap-2">
                <label className="flex-1">
                  <span className="mb-1.5 block text-[11px] uppercase tracking-wide text-muted">Amount ($)</span>
                  <input
                    type="number"
                    className="w-full rounded-lg border border-border bg-bg px-3 py-2 font-mono text-sm text-text outline-none focus:border-accent"
                    value={amount}
                    min={auction.minNextBid}
                    step={auction.minIncrement}
                    onChange={(e) => { touchedAmount.current = true; setAmount(e.target.value) }}
                    onKeyDown={(e) => { if (e.key === 'Enter') onBid() }}
                  />
                </label>
                <Button onClick={onBid} disabled={busy || (balance != null && Number(amount) > balance)}>{busy ? '…' : 'Place bid'}</Button>
              </div>
              {balance != null && Number(amount) > balance && (
                <p className="mt-2 text-[12px] text-danger">That's more than your balance ({money(balance)}).</p>
              )}
              <div className="mt-2 flex items-center justify-between">
                <span className="text-[11.5px] text-muted">Buy it now for {money(auction.buyNowPrice)} to win instantly</span>
                <button onClick={onRetract} className="text-[12px] text-muted underline hover:text-text">I'm out</button>
              </div>
              {error && <p className="mt-2 text-[12px] text-danger">{error}</p>}
            </Panel>
          )}
          {!isOpen && error && <p className="text-[12px] text-danger">{error}</p>}
        </div>

        <Panel title="Live activity" note="updates every second">
          <div ref={feedRef} className="flex max-h-[420px] flex-col gap-1.5 overflow-y-auto">
            {events.length === 0 ? (
              <p className="text-[12.5px] text-muted">No activity yet.</p>
            ) : (
              events.map((e) => (
                <div key={`${auctionId}-${e.seq}`} className="flex items-center justify-between border-b border-border/40 py-1.5 last:border-0">
                  <span className={`text-[12.5px] ${KIND_COLOR[e.kind] ?? 'text-text'}`}>{e.message}</span>
                  <span className="ml-3 shrink-0 font-mono text-[10.5px] text-muted">
                    {new Date(e.createdAt).toLocaleTimeString()}
                  </span>
                </div>
              ))
            )}
          </div>
        </Panel>
      </div>
    </div>
  )
}
