import { useState } from 'react'
import { submitBidRequest, getBidRequest } from '../lib/apiClient'
import { useSession } from '../store/session'
import type { BidRequestInput, AuctionResult } from '../types'
import { validateBidRequest } from '../lib/validate'
import { Panel } from '../components/Panel'
import { Field } from '../components/Field'
import { Button } from '../components/Button'
import { StatusPill } from '../components/StatusPill'
import { DataTable, type Column } from '../components/DataTable'
import { EmptyState } from '../components/EmptyState'
import { money } from '../lib/format'

const COUNTRIES = ['IN', 'US']
const DEVICES = ['mobile', 'desktop', 'tablet']
const CATEGORIES = ['sports', 'technology', 'entertainment', 'travel']

const EMPTY: BidRequestInput = { requestId: '', publisherId: '', adSlotId: '', country: '', device: '', category: '' }

export default function BidRequests() {
  const [form, setForm] = useState<BidRequestInput>({ ...EMPTY, requestId: `req-${Date.now()}` })
  const [errors, setErrors] = useState<string[]>([])
  const [result, setResult] = useState<AuctionResult | null>(null)
  const [lookupId, setLookupId] = useState('')
  const [lookup, setLookup] = useState<string | null>(null)
  const bids = useSession((s) => s.bids)
  const addBid = useSession((s) => s.addBid)

  function set<K extends keyof BidRequestInput>(k: K, v: string) {
    setForm((f) => ({ ...f, [k]: v }))
  }

  async function onSubmit() {
    const errs = validateBidRequest(form)
    setErrors(errs)
    if (errs.length) return
    const res = await submitBidRequest(form)
    setResult(res)
    addBid(res)
    setForm({ ...EMPTY, requestId: `req-${Date.now()}` })
  }

  async function onLookup() {
    if (!lookupId) return
    const r = await getBidRequest(lookupId)
    setLookup(`${r.requestId} · ${r.status} · ${r.country}/${r.device}/${r.category}`)
  }

  const columns: Column<AuctionResult>[] = [
    { key: 'requestId', header: 'Request', render: (r) => <span className="font-mono">{r.requestId}</span> },
    { key: 'status', header: 'Status', render: (r) => <StatusPill status={r.status} /> },
    { key: 'campaignId', header: 'Winner', render: (r) => <span className="font-mono">{r.campaignId ?? '—'}</span> },
    { key: 'bidAmount', header: 'Bid', render: (r) => <span className="font-mono">{money(r.bidAmount)}</span> },
  ]

  return (
    <div>
      <header className="mb-5">
        <h1 className="text-[22px] font-semibold">Bid Requests</h1>
        <p className="mt-1 text-[13px] text-muted">Submit a bid request and see the auction outcome</p>
      </header>

      <div className="grid grid-cols-1 gap-[18px] lg:grid-cols-2">
        <Panel title="New bid request">
          <div className="grid grid-cols-2 gap-3">
            <Field label="Request ID" value={form.requestId} onChange={(v) => set('requestId', v)} />
            <Field label="Publisher ID" value={form.publisherId} onChange={(v) => set('publisherId', v)} placeholder="publisher-1" />
            <Field label="Ad Slot ID" value={form.adSlotId} onChange={(v) => set('adSlotId', v)} placeholder="slot-1" />
            <Field label="Country" value={form.country} onChange={(v) => set('country', v)} options={COUNTRIES} />
            <Field label="Device" value={form.device} onChange={(v) => set('device', v)} options={DEVICES} />
            <Field label="Category" value={form.category} onChange={(v) => set('category', v)} options={CATEGORIES} />
          </div>
          {errors.length > 0 && (
            <ul className="mt-3 text-[12px] text-danger">{errors.map((e) => <li key={e}>• {e}</li>)}</ul>
          )}
          <div className="mt-4"><Button onClick={onSubmit}>Run auction</Button></div>
          {result && (
            <div className="mt-4 rounded-xl border border-border p-3">
              <div className="mb-1 flex items-center gap-2">
                <StatusPill status={result.status} />
                <span className="font-mono text-[13px]">{result.campaignId ?? 'no winner'}</span>
                <span className="font-mono text-[13px] text-muted">{money(result.bidAmount)}</span>
              </div>
              {result.message && <p className="text-[12px] text-muted">{result.message}</p>}
              {result.bids && result.bids.length > 0 && (
                <div className="mt-3 border-t border-border pt-3">
                  <p className="mb-2 text-[11px] uppercase tracking-wide text-muted">
                    {result.bids.length} campaigns competed · highest eligible bid wins
                  </p>
                  {result.bids.map((b) => (
                    <div key={b.campaignId} className="flex items-center justify-between border-b border-border/50 py-1.5 last:border-0">
                      <span className="font-mono text-[12.5px]">{b.campaignId}</span>
                      <div className="flex items-center gap-2.5">
                        <span className="font-mono text-[12.5px] text-muted">{money(b.bidAmount)}</span>
                        <StatusPill status={b.status} />
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </Panel>

        <Panel title="Look up a request">
          <div className="flex items-end gap-2">
            <Field label="Request ID" value={lookupId} onChange={setLookupId} placeholder="req-1001" />
            <Button variant="ghost" onClick={onLookup}>Fetch</Button>
          </div>
          {lookup && <p className="mt-3 font-mono text-[13px]">{lookup}</p>}
        </Panel>
      </div>

      <div className="mt-[18px]">
        <Panel title="Session history" note="this session">
          {bids.length === 0 ? <EmptyState message="No bids submitted yet this session." /> : <DataTable columns={columns} rows={bids} />}
        </Panel>
      </div>
    </div>
  )
}
