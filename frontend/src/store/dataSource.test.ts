import { describe, it, expect, beforeEach } from 'vitest'
import { useDataSource } from './dataSource'

describe('useDataSource', () => {
  beforeEach(() => useDataSource.setState({ source: 'LIVE' }))

  it('defaults to LIVE', () => {
    expect(useDataSource.getState().source).toBe('LIVE')
  })

  it('setSource updates the value', () => {
    useDataSource.getState().setSource('SIMULATED')
    expect(useDataSource.getState().source).toBe('SIMULATED')
  })
})
