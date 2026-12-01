import { describe, it, expect } from 'vitest'
import { resolveInitialTheme } from './theme'

describe('resolveInitialTheme', () => {
  it('uses stored value when present', () => {
    expect(resolveInitialTheme('light', true)).toBe('light')
    expect(resolveInitialTheme('dark', false)).toBe('dark')
  })
  it('falls back to dark by default when no stored value', () => {
    expect(resolveInitialTheme(null, false)).toBe('dark')
  })
  it('respects system light preference when no stored value', () => {
    expect(resolveInitialTheme(null, false)).toBe('dark')
    expect(resolveInitialTheme(null, true)).toBe('dark')
  })
})
