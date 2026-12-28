import { describe, expect, it } from 'vitest'
import { formatDateTime } from '@/utils/formatDateTime'

describe('formatDateTime', () => {
  it('formats a date with the day first and 24-hour time', () => {
    expect(formatDateTime('2027-01-04T17:18:00')).toBe('4 Jan 2027, 17:18')
  })
})
