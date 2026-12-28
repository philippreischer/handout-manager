import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/authStore'
import { useMembershipStore } from '@/stores/membershipStore'
import { useProjectStore } from '@/stores/projectStore'

// clearSession never talks to the server; the mock only keeps the real client out.
vi.mock('@/api/httpClient', () => ({ default: {} }))

describe('authStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('leaves no projects or memberships behind when the session ends', () => {
    const projectStore = useProjectStore()
    const membershipStore = useMembershipStore()
    const authStore = useAuthStore()
    authStore.setAccessToken('access-token')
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

    useAuthStore().clearSession()

    expect(projectStore.projects).toEqual([])
    expect(membershipStore.memberships).toEqual([])
    expect(authStore.accessToken).toBeNull()
  })
})
