import { describe, it, expect } from 'vitest'
import { spentPercent } from './BudgetBar'

describe('spentPercent', () => {
  it('computes spent fraction of daily budget', () => {
    expect(spentPercent(500, 347.2)).toBe(31) // spent 152.8 of 500 -> ~31%
  })
  it('returns 0 when daily is 0', () => {
    expect(spentPercent(0, 0)).toBe(0)
  })
  it('clamps to 100', () => {
    expect(spentPercent(100, -50)).toBe(100)
  })
})
