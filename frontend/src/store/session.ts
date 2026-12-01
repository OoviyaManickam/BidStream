import { create } from 'zustand'
import type { AuctionResult, Auction } from '../types'

interface SessionState {
  bids: AuctionResult[]
  auctions: Auction[]
  addBid: (b: AuctionResult) => void
  addAuction: (a: Auction) => void
}

export const useSession = create<SessionState>((set) => ({
  bids: [],
  auctions: [],
  addBid: (b) => set((s) => ({ bids: [b, ...s.bids] })),
  addAuction: (a) => set((s) => ({ auctions: [a, ...s.auctions] })),
}))
