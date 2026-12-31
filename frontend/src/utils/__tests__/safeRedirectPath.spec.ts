import { describe, expect, it } from 'vitest'
import { safeRedirectPath } from '@/utils/safeRedirectPath'

describe('safeRedirectPath', () => {
  it('returns a path on the own site', () => {
    expect(safeRedirectPath('/join/abc')).toBe('/join/abc')
  })

  it.each([
    'https://example.com',
    '//example.com',
    '/\\example.com',
    '/\t/example.com',
    'join/abc',
  ])('rejects %s', (redirect) => {
    expect(safeRedirectPath(redirect)).toBeNull()
  })

  it('rejects a missing redirect', () => {
    expect(safeRedirectPath(undefined)).toBeNull()
  })
})
