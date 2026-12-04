import { describe, it, expect } from 'vitest'
import { money, percent, duration } from './format'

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
  it('duration formats as clock m:ss and h:mm:ss', () => {
    expect(duration(9)).toBe('0:09')
    expect(duration(38)).toBe('0:38')
    expect(duration(90)).toBe('1:30')
    expect(duration(3593)).toBe('59:53')
    expect(duration(7500)).toBe('2:05:00')
    expect(duration(0)).toBe('0:00')
    expect(duration(-5)).toBe('0:00')
    expect(duration(null)).toBe('0:00')
  })
})
