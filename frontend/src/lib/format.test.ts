import { describe, it, expect } from 'vitest'
import { money, percent } from './format'

describe('format', () => {
  it('money formats to 2 decimals with $', () => {
    expect(money(347.2)).toBe('$347.20')
    expect(money(null)).toBe('—')
  })
  it('percent clamps 0..100 and rounds', () => {
    expect(percent(150)).toBe(100)
    expect(percent(-5)).toBe(0)
    expect(percent(33.4)).toBe(33)
  })
})
