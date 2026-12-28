import type { MembershipResponse } from '@/types/membership'

export function formatDisplayName(membership: MembershipResponse): string {
  return membership.nickName ?? membership.userName
}
