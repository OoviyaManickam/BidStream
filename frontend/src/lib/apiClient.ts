import { withFallback, type Resolved } from './fallback'
import { useDataSource } from '../store/dataSource'
import { MOCK_CAMPAIGNS, mockCampaign, KNOWN_CAMPAIGN_IDS } from './mock/campaigns'
import { MOCK_IMPRESSIONS } from './mock/impressions'
import type {
  AuctionResult, Auction, BidRequestInput, BidRequestRecord,
  Campaign, BudgetEligibility, Impression,
} from '../types'

const BASE = import.meta.env.VITE_API_BASE ?? ''

async function http<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${BASE}${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...init,
  })
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  return (await res.json()) as T
}

// Resolve via live, else mock; publish the resulting source to the store.
async function resolve<T>(live: () => Promise<T>, mock: () => T): Promise<T> {
  const r: Resolved<T> = await withFallback(live, mock)
  useDataSource.getState().setSource(r.source)
  return r.data
}

export function submitBidRequest(input: BidRequestInput): Promise<AuctionResult> {
  return resolve(
    () => http<AuctionResult>('/api/bid-requests', { method: 'POST', body: JSON.stringify(input) }),
    () => mockAuctionResult(input),
  )
}

export function getBidRequest(requestId: string): Promise<BidRequestRecord> {
  return resolve(
    () => http<BidRequestRecord>(`/api/bid-requests/${encodeURIComponent(requestId)}`),
    () => ({
      id: 0, requestId, publisherId: 'publisher-1', adSlotId: 'slot-1',
      country: 'IN', device: 'mobile', category: 'sports',
      timestamp: new Date().toISOString(), status: 'PROCESSED',
    }),
  )
}

export function getAuction(id: number): Promise<Auction> {
  return resolve(
    () => http<Auction>(`/api/auctions/${id}`),
    () => ({
      id, requestId: `req-${id}`, winningCampaignId: 'campaign-104',
      winningBidAmount: 2.8, status: 'WON', timestamp: new Date().toISOString(),
    }),
  )
}

export function getCampaign(campaignId: string): Promise<Campaign> {
  return resolve(
    () => http<Campaign>(`/api/budgets/${encodeURIComponent(campaignId)}`),
    () => mockCampaign(campaignId),
  )
}

export function getEligibility(campaignId: string): Promise<BudgetEligibility> {
  return resolve(
    () => http<BudgetEligibility>(`/api/budgets/${encodeURIComponent(campaignId)}/eligibility`),
    () => {
      const c = mockCampaign(campaignId)
      return { campaignId, eligible: c.active && c.remainingBudget > 0, remainingBudget: c.remainingBudget, status: 'OK' }
    },
  )
}

// amount is a QUERY PARAM (matches BudgetController), not a JSON body.
export function deductBudget(campaignId: string, amount: number): Promise<BudgetEligibility> {
  return resolve(
    () => http<BudgetEligibility>(`/api/budgets/${encodeURIComponent(campaignId)}/deduct?amount=${amount}`, { method: 'POST' }),
    () => {
      const c = mockCampaign(campaignId)
      const remaining = Math.max(0, c.remainingBudget - amount)
      MOCK_CAMPAIGNS[campaignId] = { ...c, remainingBudget: remaining }
      return { campaignId, eligible: remaining > 0, remainingBudget: remaining, status: 'OK' }
    },
  )
}

export function getImpressions(): Promise<Impression[]> {
  return resolve(() => http<Impression[]>('/api/impressions'), () => [...MOCK_IMPRESSIONS])
}

export function getImpressionsByCampaign(campaignId: string): Promise<Impression[]> {
  return resolve(
    () => http<Impression[]>(`/api/impressions/campaign/${encodeURIComponent(campaignId)}`),
    () => MOCK_IMPRESSIONS.filter((i) => i.campaignId === campaignId),
  )
}

export function getKnownCampaigns(): Promise<Campaign[]> {
  return Promise.all(KNOWN_CAMPAIGN_IDS.map((id) => getCampaign(id)))
}

// Mock auction: pick highest-bid matching campaign from the seed table.
function mockAuctionResult(input: BidRequestInput): AuctionResult {
  const winner = 'campaign-104'
  return {
    auctionId: String(Math.floor(Math.random() * 1000)),
    requestId: input.requestId,
    status: 'WON',
    campaignId: winner,
    bidAmount: 6.0,
    message: 'Auction completed (simulated)',
    bids: [
      { campaignId: 'campaign-104', bidAmount: 6.0, status: 'WON' },
      { campaignId: 'campaign-101', bidAmount: 5.25, status: 'OUTBID' },
      { campaignId: 'campaign-102', bidAmount: 4.5, status: 'OUTBID' },
      { campaignId: 'campaign-106', bidAmount: 4.2, status: 'OUTBID' },
      { campaignId: 'campaign-103', bidAmount: 3.75, status: 'OUTBID' },
      { campaignId: 'campaign-110', bidAmount: 2.6, status: 'OUTBID' },
    ],
  }
}
