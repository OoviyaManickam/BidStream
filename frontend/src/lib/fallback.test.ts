import { describe, it, expect } from 'vitest'
import { withFallback } from './fallback'

describe('withFallback', () => {
  it('returns live data with source LIVE when live resolves', async () => {
    const res = await withFallback(async () => 42, () => 0)
    expect(res).toEqual({ data: 42, source: 'LIVE' })
  })

  it('returns mock data with source SIMULATED when live rejects', async () => {
    const res = await withFallback(async () => { throw new Error('down') }, () => 7)
    expect(res).toEqual({ data: 7, source: 'SIMULATED' })
  })
})
