import { describe, it, expect, beforeEach, vi, afterEach } from 'vitest'
import { getImpressions } from './apiClient'
import { useDataSource } from '../store/dataSource'

describe('apiClient.getImpressions', () => {
  beforeEach(() => useDataSource.setState({ source: 'LIVE' }))
  afterEach(() => vi.restoreAllMocks())

  it('returns live data and sets source LIVE on success', async () => {
    vi.stubGlobal('fetch', vi.fn(async () =>
      new Response(JSON.stringify([]), { status: 200, headers: { 'Content-Type': 'application/json' } }),
    ))
    const data = await getImpressions()
    expect(Array.isArray(data)).toBe(true)
    expect(useDataSource.getState().source).toBe('LIVE')
  })

  it('falls back to mock and sets source SIMULATED on failure', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => { throw new Error('network') }))
    const data = await getImpressions()
    expect(data.length).toBeGreaterThan(0)
    expect(useDataSource.getState().source).toBe('SIMULATED')
  })
})
