import { useState } from 'react'
import { getAuction } from '../lib/apiClient'
import { useSession } from '../store/session'
import type { Auction } from '../types'
import { Panel } from '../components/Panel'
import { Field } from '../components/Field'
import { Button } from '../components/Button'
import { StatusPill } from '../components/StatusPill'
import { DataTable, type Column } from '../components/DataTable'
import { EmptyState } from '../components/EmptyState'
import { money } from '../lib/format'

export default function Auctions() {
  const [id, setId] = useState('')
  const [found, setFound] = useState<Auction | null>(null)
  const auctions = useSession((s) => s.auctions)
  const addAuction = useSession((s) => s.addAuction)

  async function onFetch() {
    const n = Number(id)
    if (Number.isNaN(n)) return
    const a = await getAuction(n)
    setFound(a)
    addAuction(a)
  }

  const columns: Column<Auction>[] = [
    { key: 'id', header: 'Auction', render: (a) => <span className="font-mono">{a.id}</span> },
    { key: 'requestId', header: 'Request', render: (a) => <span className="font-mono">{a.requestId}</span> },
    { key: 'status', header: 'Status', render: (a) => <StatusPill status={a.status} /> },
    { key: 'winner', header: 'Winner', render: (a) => <span className="font-mono">{a.winningCampaignId ?? '—'}</span> },
    { key: 'bid', header: 'Bid', render: (a) => <span className="font-mono">{money(a.winningBidAmount)}</span> },
  ]

  return (
    <div>
      <header className="mb-5">
        <h1 className="text-[22px] font-semibold">Auctions</h1>
        <p className="mt-1 text-[13px] text-muted">Look up an auction result, or review this session's auctions</p>
      </header>

      <Panel title="Look up an auction">
        <div className="flex items-end gap-2">
          <Field label="Auction ID" value={id} onChange={setId} placeholder="1" />
          <Button variant="ghost" onClick={onFetch}>Fetch</Button>
        </div>
        {found && (
          <div className="mt-3 flex items-center gap-2">
            <StatusPill status={found.status} />
            <span className="font-mono text-[13px]">{found.winningCampaignId ?? 'no winner'}</span>
            <span className="font-mono text-[13px] text-muted">{money(found.winningBidAmount)}</span>
          </div>
        )}
      </Panel>

      <div className="mt-[18px]">
        <Panel title="Session auctions" note="this session">
          {auctions.length === 0 ? <EmptyState message="No auctions yet this session." /> : <DataTable columns={columns} rows={auctions} />}
        </Panel>
      </div>
    </div>
  )
}
