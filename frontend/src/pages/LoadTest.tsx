import { useState } from 'react'
import { submitBidRequest } from '../lib/apiClient'
import { Panel } from '../components/Panel'
import { Field } from '../components/Field'
import { Button } from '../components/Button'
import { StatTile } from '../components/StatTile'
import { StatusPill } from '../components/StatusPill'
import { EmptyState } from '../components/EmptyState'

const COUNTRIES = ['IN', 'US']
const DEVICES = ['mobile', 'desktop', 'tablet']
const CATEGORIES = ['sports', 'technology', 'entertainment', 'travel', 'food']

interface Row {
  requestId: string
  status: string
  campaignId: string | null
  latencyMs: number
}

export default function LoadTest() {
  const [count, setCount] = useState('20')
  const [country, setCountry] = useState('IN')
  const [device, setDevice] = useState('mobile')
  const [category, setCategory] = useState('sports')
  const [running, setRunning] = useState(false)
  const [rows, setRows] = useState<Row[]>([])
  const [elapsed, setElapsed] = useState<number | null>(null)

  async function fire() {
    const n = Math.max(1, Math.min(100, Number(count) || 1))
    setRunning(true)
    setRows([])
    setElapsed(null)
    const base = Date.now()
    // Fire all N requests concurrently — this is the simultaneous-load demo
    const tasks = Array.from({ length: n }, (_, i) => {
      const requestId = `burst-${base}-${i}`
      const t0 = performance.now()
      return submitBidRequest({ requestId, publisherId: 'pub-load', adSlotId: 'slot-load', country, device, category })
        .then((r): Row => ({ requestId, status: r.status, campaignId: r.campaignId, latencyMs: Math.round(performance.now() - t0) }))
        .catch((): Row => ({ requestId, status: 'ERROR', campaignId: null, latencyMs: Math.round(performance.now() - t0) }))
    })
    const wallStart = performance.now()
    const results = await Promise.all(tasks)
    setElapsed(Math.round(performance.now() - wallStart))
    setRows(results)
    setRunning(false)
  }

  const won = rows.filter((r) => r.status === 'WON').length
  const noBid = rows.filter((r) => r.status === 'NO_BID').length
  const errors = rows.filter((r) => r.status === 'ERROR').length
  const avgLatency = rows.length ? Math.round(rows.reduce((s, r) => s + r.latencyMs, 0) / rows.length) : 0
  const throughput = rows.length && elapsed ? Math.round((rows.length / elapsed) * 1000) : 0

  return (
    <div>
      <header className="mb-5">
        <h1 className="text-[22px] font-semibold">Load Test</h1>
        <p className="mt-1 text-[13px] text-muted">Fire many bid requests at once — demonstrates concurrent throughput across the auction replicas</p>
      </header>

      <div className="grid grid-cols-1 gap-[18px] lg:grid-cols-[1fr_1.4fr]">
        <Panel title="Burst configuration">
          <div className="grid grid-cols-2 gap-3">
            <Field label="Concurrent requests" value={count} onChange={setCount} placeholder="20" />
            <Field label="Country" value={country} onChange={setCountry} options={COUNTRIES} />
            <Field label="Device" value={device} onChange={setDevice} options={DEVICES} />
            <Field label="Category" value={category} onChange={setCategory} options={CATEGORIES} />
          </div>
          <div className="mt-4">
            <Button onClick={fire} disabled={running}>{running ? 'Firing…' : 'Fire burst'}</Button>
          </div>
          <p className="mt-3 text-[11.5px] text-muted">
            Each request gets a unique ID and hits the gateway simultaneously. Up to 100 per burst.
          </p>
        </Panel>

        <div className="grid grid-cols-2 gap-[14px] self-start md:grid-cols-4 lg:grid-cols-2 xl:grid-cols-4">
          <StatTile label="Requests" value={String(rows.length)} detail={elapsed != null ? `${elapsed}ms wall` : 'idle'} />
          <StatTile label="Won" value={String(won)} detail={`${noBid} no-bid`} detailTone={won > 0 ? 'up' : 'muted'} />
          <StatTile label="Avg latency" value={rows.length ? `${avgLatency}ms` : '—'} detail="per request" />
          <StatTile label="Throughput" value={rows.length ? `${throughput}/s` : '—'} detail={errors ? `${errors} errors` : 'req/sec'} detailTone={errors ? 'down' : 'muted'} />
        </div>
      </div>

      <div className="mt-[18px]">
        <Panel title="Per-request results" note={rows.length ? `${rows.length} responses` : 'this burst'}>
          {rows.length === 0 ? (
            <EmptyState message="Fire a burst to see concurrent auction results." />
          ) : (
            <div className="grid grid-cols-2 gap-x-6 gap-y-1 md:grid-cols-3 lg:grid-cols-4">
              {rows.map((r) => (
                <div key={r.requestId} className="flex items-center justify-between border-b border-border/50 py-1.5">
                  <StatusPill status={r.status} />
                  <span className="font-mono text-[11.5px] text-muted">{r.campaignId ?? '—'} · {r.latencyMs}ms</span>
                </div>
              ))}
            </div>
          )}
        </Panel>
      </div>
    </div>
  )
}
