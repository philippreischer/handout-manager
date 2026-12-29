import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/authStore'
import { useInviteLinkStore } from '@/stores/inviteLinkStore'
import { useMembershipStore } from '@/stores/membershipStore'
import { useProjectStore } from '@/stores/projectStore'
import { useUserStore } from '@/stores/userStore'

// clearSession never talks to the server; the mock only keeps the real client out.
vi.mock('@/api/httpClient', () => ({ default: {} }))

describe('authStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('leaves no user data behind when the session ends', () => {
    const authStore = useAuthStore()
    const userStore = useUserStore()
    const projectStore = useProjectStore()
    const membershipStore = useMembershipStore()
    const inviteLinkStore = useInviteLinkStore()
    authStore.setAccessToken('access-token')
    userStore.user = {
      id: 1,
      email: 'ben@example.com',
      userName: 'Ben',
      createdAt: '2026-01-01T12:00:00Z',
    }
    projectStore.projects = [
      {
        id: 7,
        name: 'Curse of Strahd',
        gameSystem: null,
        description: null,
        membershipRole: 'PLAYER',
      },
    ]
    membershipStore.memberships = [
      { id: 4, userName: 'Ben', nickName: null, membershipRole: 'PLAYER', isCurrentUser: true },
    ]
    inviteLinkStore.inviteLink = { token: 'active-token', expiresAt: '2027-01-04T17:18:00Z' }

    authStore.clearSession()

    expect(authStore.accessToken).toBeNull()
    expect(userStore.user).toBeNull()
    expect(projectStore.projects).toEqual([])
    expect(membershipStore.memberships).toEqual([])
    expect(inviteLinkStore.inviteLink).toBeNull()
  })
})
