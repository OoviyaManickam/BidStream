import { useEffect, useState } from 'react'
import { getImpressions, getImpressionsByCampaign } from '../lib/apiClient'
import type { Impression } from '../types'
import { KNOWN_CAMPAIGN_IDS } from '../lib/mock/campaigns'
import { Panel } from '../components/Panel'
import { Field } from '../components/Field'
import { DataTable, type Column } from '../components/DataTable'
import { EmptyState } from '../components/EmptyState'
import { money } from '../lib/format'

export default function Impressions() {
  const [rows, setRows] = useState<Impression[]>([])
  const [filter, setFilter] = useState('')
  const [loading, setLoading] = useState(true)

  async function load(campaignId: string) {
    setLoading(true)
    setRows(campaignId ? await getImpressionsByCampaign(campaignId) : await getImpressions())
    setLoading(false)
  }

  useEffect(() => { void load('') }, [])

  const columns: Column<Impression>[] = [
    { key: 'id', header: 'ID', render: (r) => <span className="font-mono">{r.id}</span> },
    { key: 'auctionId', header: 'Auction', render: (r) => <span className="font-mono">{r.auctionId}</span> },
    { key: 'campaignId', header: 'Campaign', render: (r) => <span className="font-mono">{r.campaignId}</span> },
    { key: 'publisherId', header: 'Publisher', render: (r) => <span className="font-mono">{r.publisherId}</span> },
    { key: 'bidAmount', header: 'Bid', render: (r) => <span className="font-mono">{money(r.bidAmount)}</span> },
    { key: 'receivedAt', header: 'Received', render: (r) => <span className="text-muted">{r.receivedAt}</span> },
  ]

  return (
    <div>
      <header className="mb-5">
        <h1 className="text-[22px] font-semibold">Impressions</h1>
        <p className="mt-1 text-[13px] text-muted">Won impressions logged asynchronously via Kafka</p>
      </header>

      <Panel title="Impressions" note={`${rows.length} shown`}>
        <div className="mb-4 max-w-xs">
          <Field
            label="Filter by campaign"
            value={filter}
            onChange={(v) => { setFilter(v); void load(v) }}
            options={KNOWN_CAMPAIGN_IDS}
          />
        </div>
        {loading ? <EmptyState message="Loading…" /> : rows.length === 0 ? <EmptyState message="No impressions." /> : <DataTable columns={columns} rows={rows} />}
      </Panel>
    </div>
  )
}
