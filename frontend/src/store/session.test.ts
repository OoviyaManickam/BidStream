import { describe, it, expect, beforeEach } from 'vitest'
import { useSession } from './session'

describe('useSession', () => {
  beforeEach(() => useSession.setState({ bids: [], auctions: [] }))

  it('addBid prepends a result', () => {
    useSession.getState().addBid({
      auctionId: '1', requestId: 'req-1', status: 'WON', campaignId: 'campaign-104', bidAmount: 2.8,
    })
    expect(useSession.getState().bids[0].requestId).toBe('req-1')
  })

  it('addAuction prepends an auction', () => {
    useSession.getState().addAuction({
      id: 1, requestId: 'req-1', winningCampaignId: 'campaign-104',
      winningBidAmount: 2.8, status: 'WON', timestamp: 'now',
    })
    expect(useSession.getState().auctions).toHaveLength(1)
  })
})
