import { describe, it, expect } from 'vitest'
import { validateBidRequest } from './validate'

describe('validateBidRequest', () => {
  it('returns no errors for a complete input', () => {
    expect(validateBidRequest({
      requestId: 'req-1', publisherId: 'p1', adSlotId: 's1',
      country: 'IN', device: 'mobile', category: 'sports',
    })).toEqual([])
  })
  it('flags each missing required field', () => {
    const errs = validateBidRequest({
      requestId: '', publisherId: '', adSlotId: 's1',
      country: 'IN', device: 'mobile', category: 'sports',
    })
    expect(errs).toContain('requestId is required')
    expect(errs).toContain('publisherId is required')
  })
})
