import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { listAuctions, publishAuction, type LiveAuction } from '../lib/liveClient'
import { Panel } from '../components/Panel'
import { Button } from '../components/Button'
import { Field } from '../components/Field'
import { AuctionStatusPill } from '../components/AuctionStatusPill'
import { StatusPill } from '../components/StatusPill'
import { EmptyState } from '../components/EmptyState'
import { money, duration } from '../lib/format'

function Countdown({ a }: { a: LiveAuction }) {
  if (a.status === 'CLOSED') {
    return <span className="text-[11.5px] text-muted">{a.winnerName ? `won by ${a.winnerName}` : 'no winner'}</span>
  }
  const scheduled = a.status === 'SCHEDULED'
  const secs = scheduled ? a.secondsUntilStart : a.secondsLeft
  if (secs == null) return <span className="text-[11.5px] italic text-muted">waiting for first bid</span>
  const urgent = !scheduled && secs <= 60
  const clockColor = urgent ? 'text-danger' : scheduled ? 'text-muted' : 'text-accent'
  return (
    <span className="inline-flex items-center gap-1.5 rounded-md border border-border bg-bg px-2 py-1">
      <span className="text-[9px] font-semibold uppercase tracking-wider text-muted">{scheduled ? 'opens' : 'closes'}</span>
      <span className={`font-mono text-[13px] font-semibold tabular-nums tracking-wider ${clockColor}`}>{duration(secs)}</span>
    </span>
  )
}

function AuctionCard({ a, onEnter }: { a: LiveAuction; onEnter: (id: number) => void }) {
  return (
    <Panel title={a.campaignName} note={`by ${a.ownerName ?? 'unknown'}`}>
      <div className="mb-3 flex items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <AuctionStatusPill status={a.status} />
          {a.status === 'CLOSED' && a.winnerName && <StatusPill status="WON" />}
        </div>
        <Countdown a={a} />
      </div>
      <div className="space-y-1.5 text-[12.5px]">
        <div className="flex justify-between">
          <span className="text-muted">Current highest</span>
          <span className="font-mono">{a.currentHighAmount > 0 ? `${money(a.currentHighAmount)} · ${a.currentHighBidder}` : '—'}</span>
        </div>
        <div className="flex justify-between">
          <span className="text-muted">Start / min raise</span>
          <span className="font-mono">{money(a.startingPrice)} / {money(a.minIncrement)}</span>
        </div>
        <div className="flex justify-between">
          <span className="text-muted">Buy-now</span>
          <span className="font-mono">{money(a.buyNowPrice)}</span>
        </div>
      </div>
      <div className="mt-4">
        <Button variant={a.status === 'OPEN' ? 'primary' : 'ghost'} onClick={() => onEnter(a.id)} className="w-full">
          {a.status === 'OPEN' ? 'Enter room & bid' : 'View room'}
        </Button>
      </div>
    </Panel>
  )
}

const EMPTY_FORM = { campaignName: '', description: '', startingPrice: '50', minIncrement: '5', buyNowPrice: '200', antiSnipeSeconds: '30', startAt: '', endAt: '' }

export default function LiveAuctions() {
  const [auctions, setAuctions] = useState<LiveAuction[]>([])
  const [error, setError] = useState<string | null>(null)
  const [showPublish, setShowPublish] = useState(false)
  const [form, setForm] = useState({ ...EMPTY_FORM })
  const [startNow, setStartNow] = useState(true)
  const [publishing, setPublishing] = useState(false)
  const [publishError, setPublishError] = useState<string | null>(null)
  const navigate = useNavigate()

  useEffect(() => {
    let alive = true
    const load = () => listAuctions().then((a) => { if (alive) setAuctions(a) }).catch((e) => { if (alive) setError(e.message) })
    load()
    const t = setInterval(load, 2000)
    return () => { alive = false; clearInterval(t) }
  }, [])

  const live = auctions.filter((a) => a.status === 'OPEN')
  const upcoming = auctions.filter((a) => a.status === 'SCHEDULED')
  const ended = auctions.filter((a) => a.status === 'CLOSED')

  function set<K extends keyof typeof form>(k: K, v: string) { setForm((f) => ({ ...f, [k]: v })) }

  async function submitPublish() {
    setPublishError(null)
    if (!form.campaignName.trim()) { setPublishError('Campaign name is required'); return }
    if (!form.endAt) { setPublishError('End date & time is required'); return }
    const startAt = startNow ? null : (form.startAt ? new Date(form.startAt).toISOString() : null)
    if (!startNow && !form.startAt) { setPublishError('Pick a start date & time, or choose "Start now"'); return }
    const endAtIso = new Date(form.endAt).toISOString()
    const effectiveStartMs = startAt ? new Date(startAt).getTime() : Date.now()
    if (new Date(endAtIso).getTime() <= effectiveStartMs) { setPublishError('End must be after the start time'); return }
    setPublishing(true)
    try {
      await publishAuction({
        campaignName: form.campaignName.trim(),
        startingPrice: Number(form.startingPrice),
        minIncrement: Number(form.minIncrement),
        buyNowPrice: Number(form.buyNowPrice),
        antiSnipeSeconds: Number(form.antiSnipeSeconds),
        startAt,
        endAt: endAtIso,
        description: form.description.trim(),
      })
      setForm({ ...EMPTY_FORM })
      setStartNow(true)
      setShowPublish(false)
      setAuctions(await listAuctions())
    } catch (e) {
      setPublishError(e instanceof Error ? e.message : 'Publish failed')
    } finally {
      setPublishing(false)
    }
  }

  const enter = (id: number) => navigate(`/live/${id}`)

  const Section = ({ title, items, empty }: { title: string; items: LiveAuction[]; empty: string }) => (
    <section className="mb-7">
      <h2 className="mb-3 text-[13px] font-semibold uppercase tracking-wide text-muted">{title} · {items.length}</h2>
      {items.length === 0 ? (
        <EmptyState message={empty} />
      ) : (
        <div className="grid grid-cols-1 gap-[14px] md:grid-cols-2 xl:grid-cols-3">
          {items.map((a) => <AuctionCard key={a.id} a={a} onEnter={enter} />)}
        </div>
      )}
    </section>
  )

  return (
    <div>
      <header className="mb-5 flex items-start justify-between">
        <div>
          <h1 className="text-[22px] font-semibold">Live Auctions</h1>
          <p className="mt-1 text-[13px] text-muted">Publish a campaign auction or join a room and bid in real time</p>
        </div>
        <Button onClick={() => setShowPublish((s) => !s)}>{showPublish ? 'Close' : '+ Publish auction'}</Button>
      </header>

      {error && <p className="mb-3 text-[12px] text-danger">{error}</p>}

      {showPublish && (
        <div className="mb-7">
          <Panel title="Publish a new auction">
            <div className="grid grid-cols-2 gap-3 md:grid-cols-3">
              <Field label="Campaign name" value={form.campaignName} onChange={(v) => set('campaignName', v)} placeholder="Nike Sports — Homepage" />
              <Field label="Starting price ($)" value={form.startingPrice} onChange={(v) => set('startingPrice', v)} />
              <Field label="Min raise ($)" value={form.minIncrement} onChange={(v) => set('minIncrement', v)} />
              <Field label="Buy-now ($)" value={form.buyNowPrice} onChange={(v) => set('buyNowPrice', v)} />
              <Field label="Soft-close (s)" value={form.antiSnipeSeconds} onChange={(v) => set('antiSnipeSeconds', v)} />
            </div>
            <label className="mt-3 block">
              <span className="mb-1.5 block text-[11px] uppercase tracking-wide text-muted">Description (optional)</span>
              <textarea
                className="w-full resize-y rounded-lg border border-border bg-bg px-3 py-2 text-sm text-text outline-none focus:border-accent"
                rows={3}
                value={form.description}
                onChange={(e) => set('description', e.target.value)}
                placeholder="What is this ad slot about? Audience, placement, reach…"
              />
            </label>
            <div className="mt-3 space-y-3">
              <label className="flex items-center gap-2 text-[13px]">
                <input type="checkbox" checked={startNow} onChange={(e) => setStartNow(e.target.checked)} />
                <span>Start now</span>
              </label>
              {!startNow && (
                <label className="block">
                  <span className="mb-1.5 block text-[11px] uppercase tracking-wide text-muted">Starts at</span>
                  <input
                    type="datetime-local"
                    className="w-full rounded-lg border border-border bg-bg px-3 py-2 text-sm text-text outline-none focus:border-accent"
                    value={form.startAt}
                    onChange={(e) => set('startAt', e.target.value)}
                  />
                </label>
              )}
              <label className="block">
                <span className="mb-1.5 block text-[11px] uppercase tracking-wide text-muted">Ends at (required)</span>
                <input
                  type="datetime-local"
                  className="w-full rounded-lg border border-border bg-bg px-3 py-2 text-sm text-text outline-none focus:border-accent"
                  value={form.endAt}
                  onChange={(e) => set('endAt', e.target.value)}
                />
              </label>
            </div>
            {publishError && <p className="mt-3 text-[12px] text-danger">{publishError}</p>}
            <div className="mt-4"><Button onClick={submitPublish} disabled={publishing}>{publishing ? 'Publishing…' : 'Publish'}</Button></div>
          </Panel>
        </div>
      )}

      <Section title="Live now" items={live} empty="No live auctions right now." />
      <Section title="Upcoming" items={upcoming} empty="Nothing scheduled." />
      <Section title="Ended" items={ended} empty="No completed auctions yet." />
    </div>
  )
}
