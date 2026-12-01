import type { Impression } from '../../types'

export const MOCK_IMPRESSIONS: Impression[] = [
  { id: 1, auctionId: 1, requestId: 'req-1001', campaignId: 'campaign-104', publisherId: 'publisher-1', bidAmount: 2.8, eventTimestamp: '2024-01-15T10:30:00', receivedAt: '2024-01-15T10:30:01' },
  { id: 2, auctionId: 2, requestId: 'req-1002', campaignId: 'campaign-102', publisherId: 'publisher-2', bidAmount: 2.2, eventTimestamp: '2024-01-15T10:31:00', receivedAt: '2024-01-15T10:31:01' },
  { id: 3, auctionId: 3, requestId: 'req-1003', campaignId: 'campaign-109', publisherId: 'publisher-1', bidAmount: 4.0, eventTimestamp: '2024-01-15T10:32:00', receivedAt: '2024-01-15T10:32:01' },
  { id: 4, auctionId: 4, requestId: 'req-1004', campaignId: 'campaign-105', publisherId: 'publisher-3', bidAmount: 3.5, eventTimestamp: '2024-01-15T10:33:00', receivedAt: '2024-01-15T10:33:01' },
]
