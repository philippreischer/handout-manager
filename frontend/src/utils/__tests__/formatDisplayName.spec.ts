import { describe, expect, it } from 'vitest'
import { formatDisplayName } from '@/utils/formatDisplayName'
import type { MembershipResponse } from '@/types/membership'

const MEMBERSHIP: MembershipResponse = {
  id: 4,
  userName: 'Ben',
  nickName: 'Van Richten',
  membershipRole: 'PLAYER',
  isCurrentUser: false,
}

describe('formatDisplayName', () => {
  it('returns the nickname when there is one', () => {
    expect(formatDisplayName(MEMBERSHIP)).toBe('Van Richten')
  })

  it('falls back to the user name without a nickname', () => {
    expect(formatDisplayName({ ...MEMBERSHIP, nickName: null })).toBe('Ben')
  })
})
