import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { StatusPill, statusVariant } from './StatusPill'

describe('statusVariant', () => {
  it('maps statuses to variants', () => {
    expect(statusVariant('WON')).toBe('success')
    expect(statusVariant('NO_BID')).toBe('warning')
    expect(statusVariant('INSUFFICIENT_BUDGET')).toBe('danger')
    expect(statusVariant('PENDING')).toBe('neutral')
  })
})

describe('StatusPill', () => {
  it('renders the label', () => {
    render(<StatusPill status="WON" />)
    expect(screen.getByText('WON')).toBeInTheDocument()
  })
})
