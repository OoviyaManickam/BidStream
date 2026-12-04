import { useAuth } from '../store/auth'

export interface LiveAuction {
  id: number
  campaignName: string
  ownerName: string | null
  description: string | null
  status: 'SCHEDULED' | 'OPEN' | 'CLOSED'
  startingPrice: number
  minIncrement: number
  buyNowPrice: number
  currentHighAmount: number
  currentHighBidder: string | null
  minNextBid: number
  secondsUntilStart: number | null
  secondsLeft: number | null
  winnerName: string | null
}

export interface BidResult {
  accepted: boolean
  status: string
  currentHigh: number
  currentHighBidder: string | null
  winner: string | null
  closed: boolean
  minNextBid: number
  reason: string | null
}

export interface LiveEvent {
  seq: number
  kind: 'OPEN' | 'BID' | 'RETRACT' | 'BUYNOW' | 'CLOSE'
  actorName: string | null
  amount: number | null
  message: string
  createdAt: string
}

export interface History {
  username: string
  bids: { auctionId: number; campaignName: string; amount: number; at: string }[]
  wins: { auctionId: number; campaignName: string; amount: number }[]
}

export interface Wallet {
  balance: number
}

export interface UserNotification {
  id: number
  username: string
  auctionId: number
  auctionName: string
  type: 'OUTBID' | 'WON' | 'BID_ACCEPTED' | 'AUCTION_CLOSED'
  message: string
  read: boolean
  createdAt: string
}

export interface PublishAuctionInput {
  campaignName: string
  startingPrice: number
  minIncrement: number
  buyNowPrice: number
  antiSnipeSeconds: number
  startAt: string | null // ISO instant, or null = open now
  endAt: string // ISO instant — required hard end deadline
  description: string // optional free-text; '' when omitted
}

// All calls go through the API Gateway (Vite proxies /api -> :8080).
async function api<T>(path: string, init?: RequestInit): Promise<T> {
  const token = useAuth.getState().token
  const res = await fetch(`/api${path}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    ...init,
  })
  if (res.status === 401) {
    useAuth.getState().clear()
    throw new Error('Your session expired — please sign in again.')
  }
  if (res.status === 429) {
    throw new Error('Too many bids too fast — slow down a moment (rate limited).')
  }
  if (!res.ok) {
    let message = `Request failed (${res.status})`
    try {
      const body = await res.json()
      if (body?.message) message = body.message
    } catch { /* non-JSON */ }
    throw new Error(message)
  }
  const text = await res.text()
  return (text ? JSON.parse(text) : null) as T
}

// auth-service
export function register(username: string, password: string) {
  return api<{ token: string; username: string }>('/auth/register', {
    method: 'POST', body: JSON.stringify({ username, password }),
  })
}
export function login(username: string, password: string) {
  return api<{ token: string; username: string }>('/auth/login', {
    method: 'POST', body: JSON.stringify({ username, password }),
  })
}

// auction-service
export function listAuctions() {
  return api<LiveAuction[]>('/live-auctions')
}
export function getAuction(id: number) {
  return api<LiveAuction>(`/live-auctions/${id}`)
}
export function publishAuction(input: PublishAuctionInput) {
  return api<LiveAuction>('/live-auctions', { method: 'POST', body: JSON.stringify(input) })
}

// bidding-service
export function placeBid(id: number, amount: number) {
  return api<BidResult>(`/bids/${id}`, { method: 'POST', body: JSON.stringify({ amount }) })
}
export function retract(id: number) {
  return api<BidResult>(`/bids/${id}/retract`, { method: 'POST' })
}

// wallet (bidding-service)
export function getWallet() {
  return api<Wallet>('/wallet')
}
export function addFunds(amount: number) {
  return api<Wallet>('/wallet/topup', { method: 'POST', body: JSON.stringify({ amount }) })
}

// feed-service
export function getEvents(id: number, sinceSeq: number) {
  return api<LiveEvent[]>(`/feed/${id}?sinceSeq=${sinceSeq}`)
}
export function getHistory() {
  return api<History>('/feed/me/history')
}

// notification-service
export function getNotifications() {
  return api<UserNotification[]>('/notifications')
}
export function getUnreadCount() {
  return api<{ count: number }>('/notifications/unread-count')
}
export function markNotificationRead(id: number) {
  return api<void>(`/notifications/${id}/read`, { method: 'PUT' })
}
export function markAllNotificationsRead() {
  return api<void>('/notifications/read-all', { method: 'PUT' })
}
