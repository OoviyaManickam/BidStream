import type { BidRequestInput } from '../types'

const REQUIRED: (keyof BidRequestInput)[] = [
  'requestId', 'publisherId', 'adSlotId', 'country', 'device', 'category',
]

export function validateBidRequest(input: BidRequestInput): string[] {
  return REQUIRED.filter((k) => !input[k] || input[k].trim() === '').map((k) => `${k} is required`)
}
