export type DataSource = 'LIVE' | 'SIMULATED'

export type AuctionStatus = 'WON' | 'NO_BID' | 'PENDING'

export type BidStatus = 'WON' | 'OUTBID' | 'INELIGIBLE'

export interface CampaignBid {
  campaignId: string
  bidAmount: number
  status: BidStatus
}

export interface BidRequestInput {
  requestId: string
  publisherId: string
  adSlotId: string
  country: string
  device: string
  category: string
}

export interface AuctionResult {
  auctionId: string | null
  requestId: string
  status: AuctionStatus
  campaignId: string | null
  bidAmount: number | null
  message?: string
  bids?: CampaignBid[]
}

export interface BidRequestRecord {
  id: number
  requestId: string
  publisherId: string
  adSlotId: string
  country: string
  device: string
  category: string
  timestamp: string
  status: string
}

export interface Auction {
  id: number
  requestId: string
  winningCampaignId: string | null
  winningBidAmount: number | null
  status: string
  timestamp: string
}

export interface Campaign {
  id: string
  name: string
  dailyBudget: number
  remainingBudget: number
  active: boolean
}

export interface BudgetEligibility {
  campaignId: string
  eligible: boolean
  remainingBudget: number | null
  status: string
  message?: string
}

export interface Impression {
  id: number
  auctionId: number | string
  requestId: string
  campaignId: string
  publisherId: string
  bidAmount: number
  eventTimestamp: string
  receivedAt: string
}
